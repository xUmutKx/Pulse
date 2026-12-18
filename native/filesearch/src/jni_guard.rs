//! A panic in Rust code called from Java must not abort the whole app (a `panic = "abort"` build, or a panic unwinding out of an
//! `extern "system"` function, kills the process with SIGABRT). Every JNI entry point runs its body through [guard]: a panic is
//! caught, written to logcat, and the call answers its fallback value (0, false, null) instead.
use std::panic::{catch_unwind, AssertUnwindSafe};

pub fn guard<T>(what: &str, fallback: T, f: impl FnOnce() -> T) -> T {
    match catch_unwind(AssertUnwindSafe(f)) {
        Ok(v) => v,
        Err(e) => {
            let msg = e.downcast_ref::<&str>().map(|s| s.to_string()).or_else(|| e.downcast_ref::<String>().cloned()).unwrap_or_default();
            log(&format!("panic in {what}: {msg}"));
            fallback
        }
    }
}

#[cfg(target_os = "android")]
fn log(msg: &str) {
    #[link(name = "log")]
    extern "C" {
        fn __android_log_write(prio: i32, tag: *const std::os::raw::c_char, text: *const std::os::raw::c_char) -> i32;
    }
    let text = std::ffi::CString::new(msg.replace('\0', " ")).unwrap_or_default();
    // 6 = ANDROID_LOG_ERROR
    unsafe { __android_log_write(6, c"PulseRust".as_ptr(), text.as_ptr()) };
}

#[cfg(not(target_os = "android"))]
fn log(msg: &str) {
    eprintln!("PulseRust: {msg}");
}
