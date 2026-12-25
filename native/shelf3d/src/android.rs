
use crate::{GameBox, Shelf};
use jni::objects::{JByteArray, JClass, JObject};
use jni::sys::{jboolean, jfloat, jint, jlong};
use jni::JNIEnv;
use raw_window_handle::{AndroidDisplayHandle, AndroidNdkWindowHandle, RawDisplayHandle, RawWindowHandle};
use std::sync::atomic::{AtomicBool, AtomicI32, Ordering};
use std::sync::Arc;

struct State {
    surface: wgpu::Surface<'static>,
    device: Arc<wgpu::Device>,
    queue: Arc<wgpu::Queue>,
    config: wgpu::SurfaceConfiguration,
    shelf: Shelf,
    pending: Vec<GameBox>,
    bad: Arc<AtomicBool>,
    // last: the surface is given back before its window
    _window: ndk::native_window::NativeWindow,
}

fn st<'a>(h: jlong) -> &'a mut State {
    unsafe { &mut *(h as *mut State) }
}

/// Which graphics interface to draw with: 0 the best one, 1 OpenGL ES only, 2 Vulkan only.
static PREFER: AtomicI32 = AtomicI32::new(0);

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_prefer(_e: JNIEnv, _c: JClass, i: jint) {
    PREFER.store(i, Ordering::Relaxed);
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_create(env: JNIEnv, _c: JClass, surface: JObject, w: jint, h: jint) -> jlong {
    crate::jni_guard::guard("create", 0, move || {
        let window = match unsafe { ndk::native_window::NativeWindow::from_surface(env.get_raw() as *mut _, surface.as_raw() as *mut _) } {
            Some(w) => w,
            None => return 0,
        };
        let backends = match PREFER.load(Ordering::Relaxed) { 1 => wgpu::Backends::GL, 2 => wgpu::Backends::VULKAN, _ => wgpu::Backends::all() };
        let instance = wgpu::Instance::new(&wgpu::InstanceDescriptor { backends, ..Default::default() });
        let handle = RawWindowHandle::AndroidNdk(AndroidNdkWindowHandle::new(window.ptr().cast()));
        let surf = match unsafe { instance.create_surface_unsafe(wgpu::SurfaceTargetUnsafe::RawHandle { raw_display_handle: RawDisplayHandle::Android(AndroidDisplayHandle::new()), raw_window_handle: handle }) } {
            Ok(s) => s,
            Err(_) => return 0,
        };
        let adapter = match pollster::block_on(instance.request_adapter(&wgpu::RequestAdapterOptions { power_preference: wgpu::PowerPreference::HighPerformance, compatible_surface: Some(&surf), force_fallback_adapter: false })) {
            Ok(a) => a,
            Err(_) => return 0,
        };
        // no more is asked for than the shelf needs: an older phone's OpenGL ES 3.0 has no compute shaders or storage buffers, and refused the usual limits
        let (device, queue) = match pollster::block_on(adapter.request_device(&wgpu::DeviceDescriptor { required_limits: wgpu::Limits::downlevel_webgl2_defaults().using_resolution(adapter.limits()), ..Default::default() })) {
            Ok(x) => x,
            Err(_) => return 0,
        };
        // an error of the driver is remembered and told by [frame], so that the app can try another way
        let bad = Arc::new(AtomicBool::new(false));
        let b2 = bad.clone();
        device.on_uncaptured_error(Box::new(move |_e: wgpu::Error| b2.store(true, Ordering::Relaxed)));
        let caps = surf.get_capabilities(&adapter);
        if caps.formats.is_empty() || caps.alpha_modes.is_empty() {
            return 0;
        }
        let format = caps.formats.iter().copied().find(|f| f.is_srgb()).unwrap_or(caps.formats[0]);
        let config = wgpu::SurfaceConfiguration { usage: wgpu::TextureUsages::RENDER_ATTACHMENT, format, width: w.max(1) as u32, height: h.max(1) as u32, present_mode: wgpu::PresentMode::Fifo, desired_maximum_frame_latency: 2, alpha_mode: caps.alpha_modes[0], view_formats: vec![] };
        surf.configure(&device, &config);
        let smooth = adapter.get_texture_format_features(format).flags.sample_count_supported(4);
        let (device, queue) = (Arc::new(device), Arc::new(queue));
        let shelf = Shelf::new(device.clone(), queue.clone(), format, config.width, config.height, smooth);
        if bad.load(Ordering::Relaxed) {
            return 0;
        }
        Box::into_raw(Box::new(State { surface: surf, device, queue, config, shelf, pending: Vec::new(), bad, _window: window })) as jlong
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_destroy(_e: JNIEnv, _c: JClass, h: jlong) {
    crate::jni_guard::guard("destroy", (), move || {
        if h != 0 {
            unsafe { drop(Box::from_raw(h as *mut State)) };
        }
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_resize(_e: JNIEnv, _c: JClass, h: jlong, w: jint, hh: jint) {
    crate::jni_guard::guard("resize", (), move || {
        let s = st(h);
        s.config.width = w.max(1) as u32;
        s.config.height = hh.max(1) as u32;
        s.surface.configure(&s.device, &s.config);
        s.shelf.resize(s.config.width, s.config.height);
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_addGame<'l>(env: JNIEnv<'l>, _c: JClass<'l>, h: jlong, front: JByteArray<'l>, fw: jint, fh: jint, back: JByteArray<'l>, bw: jint, bh: jint, r: jfloat, g: jfloat, b: jfloat) {
    crate::jni_guard::guard("addGame", (), move || {
        let s = st(h);
        let f = env.convert_byte_array(&front).unwrap_or_default();
        let back = if back.is_null() { None } else { env.convert_byte_array(&back).ok().map(|d| (d, bw as u32, bh as u32)) };
        if f.len() as i64 >= fw as i64 * fh as i64 * 4 && fw > 0 && fh > 0 {
            s.pending.push(GameBox { front: f, fw: fw as u32, fh: fh as u32, back, side: [r, g, b] });
        }
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_commit(_e: JNIEnv, _c: JClass, h: jlong) {
    crate::jni_guard::guard("commit", (), move || {
        let s = st(h);
        let g = std::mem::take(&mut s.pending);
        s.shelf.set_games(g);
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_drag(_e: JNIEnv, _c: JClass, h: jlong, di: jfloat) {
    crate::jni_guard::guard("drag", (), move || {
        st(h).shelf.drag(di);
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_release(_e: JNIEnv, _c: JClass, h: jlong, v: jfloat) {
    crate::jni_guard::guard("release", (), move || {
        st(h).shelf.release(v);
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_select(_e: JNIEnv, _c: JClass, h: jlong, i: jint) {
    crate::jni_guard::guard("select", (), move || {
        st(h).shelf.select(i.max(0) as usize);
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_flip(_e: JNIEnv, _c: JClass, h: jlong, back: jboolean) {
    crate::jni_guard::guard("flip", (), move || {
        st(h).shelf.flip(back != 0);
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_selected(_e: JNIEnv, _c: JClass, h: jlong) -> jint {
    crate::jni_guard::guard("selected", 0, move || {
        st(h).shelf.selected() as jint
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_flipped(_e: JNIEnv, _c: JClass, h: jlong) -> jboolean {
    crate::jni_guard::guard("flipped", 0, move || {
        st(h).shelf.flipped() as jboolean
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_frame(_e: JNIEnv, _c: JClass, h: jlong, dt: jfloat) -> jboolean {
    crate::jni_guard::guard("frame", 0, move || {
        let s = st(h);
        if s.bad.load(Ordering::Relaxed) {
            return 0;
        }
        s.shelf.update(dt);
        match s.surface.get_current_texture() {
            Ok(t) => {
                let view = t.texture.create_view(&Default::default());
                s.shelf.render(&view);
                t.present();
                1
            }
            Err(wgpu::SurfaceError::Outdated) | Err(wgpu::SurfaceError::Lost) => {
                s.surface.configure(&s.device, &s.config);
                1
            }
            Err(_) => 0,
        }
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_startLaunch(_e: JNIEnv, _c: JClass, h: jlong) {
    crate::jni_guard::guard("startLaunch", (), move || {
        st(h).shelf.start_launch();
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_cancelLaunch(_e: JNIEnv, _c: JClass, h: jlong) {
    crate::jni_guard::guard("cancelLaunch", (), move || {
        st(h).shelf.cancel_launch();
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_launchDone(_e: JNIEnv, _c: JClass, h: jlong) -> jboolean {
    crate::jni_guard::guard("launchDone", 0, move || {
        st(h).shelf.launch_done() as jboolean
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_restartIntro(_e: JNIEnv, _c: JClass, h: jlong) {
    crate::jni_guard::guard("restartIntro", (), move || {
        st(h).shelf.restart_intro();
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_setCount(_e: JNIEnv, _c: JClass, h: jlong, n: jint) {
    crate::jni_guard::guard("setCount", (), move || {
        st(h).shelf.set_count(n.max(0) as usize);
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_setBox<'l>(env: JNIEnv<'l>, _c: JClass<'l>, h: jlong, i: jint, front: JByteArray<'l>, fw: jint, fh: jint, back: JByteArray<'l>, bw: jint, bh: jint, r: jfloat, g: jfloat, b: jfloat) {
    crate::jni_guard::guard("setBox", (), move || {
        let s = st(h);
        let f = env.convert_byte_array(&front).unwrap_or_default();
        let back = if back.is_null() { None } else { env.convert_byte_array(&back).ok().map(|d| (d, bw as u32, bh as u32)) };
        if f.len() as i64 >= fw as i64 * fh as i64 * 4 && fw > 0 && fh > 0 {
            s.shelf.set_box(i.max(0) as usize, GameBox { front: f, fw: fw as u32, fh: fh as u32, back, side: [r, g, b] });
        }
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_clearBox(_e: JNIEnv, _c: JClass, h: jlong, i: jint) {
    crate::jni_guard::guard("clearBox", (), move || {
        st(h).shelf.clear_box(i.max(0) as usize);
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_rotate(_e: JNIEnv, _c: JClass, h: jlong, d: jfloat) {
    crate::jni_guard::guard("rotate", (), move || {
        st(h).shelf.rotate(d);
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_openCase(_e: JNIEnv, _c: JClass, h: jlong) {
    crate::jni_guard::guard("openCase", (), move || {
        st(h).shelf.open_case();
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_closeCase(_e: JNIEnv, _c: JClass, h: jlong) {
    crate::jni_guard::guard("closeCase", (), move || {
        st(h).shelf.close_case();
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_caseOpen(_e: JNIEnv, _c: JClass, h: jlong) -> jboolean {
    crate::jni_guard::guard("caseOpen", 0, move || {
        st(h).shelf.case_open() as jboolean
    })
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_gamehub_NativeShelf_setRoom(_e: JNIEnv, _c: JClass, h: jlong, back: jint, shelf: jint, light: jint, stand: jint, lite: jboolean, r: jfloat, g: jfloat, b: jfloat) {
    crate::jni_guard::guard("setRoom", (), move || {
        st(h).shelf.set_room(crate::Room { back: back as u8, shelf: shelf as u8, light: light as u8, stand: stand as u8, lite: lite != 0, accent: [r, g, b] });
    })
}
