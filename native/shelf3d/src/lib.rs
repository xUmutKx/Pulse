
use bytemuck::{Pod, Zeroable};
use glam::{Mat4, Quat, Vec3};
use std::sync::Arc;

#[cfg(target_os = "android")]
mod android;
#[cfg(target_os = "android")]
mod jni_guard;

const SAMPLES: u32 = 4;
const DEPTH: wgpu::TextureFormat = wgpu::TextureFormat::Depth32Float;

pub struct GameBox {
    pub front: Vec<u8>, // RGBA8
    pub fw: u32,
    pub fh: u32,
    pub back: Option<(Vec<u8>, u32, u32)>,
    pub side: [f32; 3],
}

#[repr(C)]
#[derive(Clone, Copy, Pod, Zeroable)]
struct Vertex {
    pos: [f32; 3],
    normal: [f32; 3],
    uv: [f32; 2],
    tint: [f32; 4],
}

#[repr(C)]
#[derive(Clone, Copy, Pod, Zeroable)]
struct Globals {
    vp: [[f32; 4]; 4],
    eye: [f32; 4],
    time: [f32; 4],
}

struct GpuBox {
    front: wgpu::BindGroup,
    back: wgpu::BindGroup,
    plain: wgpu::BindGroup,
    side: [f32; 3],
    ratio: f32, // width / height of the front picture
}

pub struct Shelf {
    device: Arc<wgpu::Device>,
    queue: Arc<wgpu::Queue>,
    format: wgpu::TextureFormat,
    w: u32,
    h: u32,
    msaa: Option<wgpu::TextureView>,
    depth: Option<wgpu::TextureView>,
    globals_buf: wgpu::Buffer,
    globals_bg: wgpu::BindGroup,
    tex_layout: wgpu::BindGroupLayout,
    sampler: wgpu::Sampler,
    p_bg: wgpu::RenderPipeline,
    p_box: wgpu::RenderPipeline,
    p_ref: wgpu::RenderPipeline,
    vbuf: wgpu::Buffer,
    vcap: u64,
    boxes: Vec<Option<GpuBox>>,
    blank: wgpu::BindGroup,
    pub scroll: f32,
    target: f32,
    vel: f32,
    dragging: bool,
    flip: f32,
    flip_to: f32,
    time: f32,
    intro: f32,
    launch: f32,
    launching: bool,
    spin: f32,
    spin_to: f32,
    open: f32,
    insert: f32,
    opened: bool,
}

fn mip_chain(data: &[u8], w: u32, h: u32) -> Vec<(Vec<u8>, u32, u32)> {
    let mut out = vec![(data.to_vec(), w, h)];
    loop {
        let (prev, pw, ph) = out.last().unwrap();
        if *pw <= 1 && *ph <= 1 {
            break;
        }
        let (nw, nh) = ((*pw / 2).max(1), (*ph / 2).max(1));
        let mut n = vec![0u8; (nw * nh * 4) as usize];
        for y in 0..nh {
            for x in 0..nw {
                for c in 0..4 {
                    let mut s = 0u32;
                    for (dx, dy) in [(0, 0), (1, 0), (0, 1), (1, 1)] {
                        let sx = (x * 2 + dx).min(*pw - 1);
                        let sy = (y * 2 + dy).min(*ph - 1);
                        s += prev[((sy * *pw + sx) * 4 + c) as usize] as u32;
                    }
                    n[((y * nw + x) * 4 + c) as usize] = (s / 4) as u8;
                }
            }
        }
        out.push((n, nw, nh));
    }
    out
}

impl Shelf {
    pub fn new(device: Arc<wgpu::Device>, queue: Arc<wgpu::Queue>, format: wgpu::TextureFormat, w: u32, h: u32) -> Shelf {
        let shader = device.create_shader_module(wgpu::ShaderModuleDescriptor { label: Some("shelf"), source: wgpu::ShaderSource::Wgsl(include_str!("shader.wgsl").into()) });
        let g_layout = device.create_bind_group_layout(&wgpu::BindGroupLayoutDescriptor {
            label: None,
            entries: &[wgpu::BindGroupLayoutEntry { binding: 0, visibility: wgpu::ShaderStages::VERTEX_FRAGMENT, ty: wgpu::BindingType::Buffer { ty: wgpu::BufferBindingType::Uniform, has_dynamic_offset: false, min_binding_size: None }, count: None }],
        });
        let tex_layout = device.create_bind_group_layout(&wgpu::BindGroupLayoutDescriptor {
            label: None,
            entries: &[
                wgpu::BindGroupLayoutEntry { binding: 0, visibility: wgpu::ShaderStages::FRAGMENT, ty: wgpu::BindingType::Texture { sample_type: wgpu::TextureSampleType::Float { filterable: true }, view_dimension: wgpu::TextureViewDimension::D2, multisampled: false }, count: None },
                wgpu::BindGroupLayoutEntry { binding: 1, visibility: wgpu::ShaderStages::FRAGMENT, ty: wgpu::BindingType::Sampler(wgpu::SamplerBindingType::Filtering), count: None },
            ],
        });
        let pl = device.create_pipeline_layout(&wgpu::PipelineLayoutDescriptor { label: None, bind_group_layouts: &[&g_layout, &tex_layout], push_constant_ranges: &[] });
        let globals_buf = device.create_buffer(&wgpu::BufferDescriptor { label: None, size: std::mem::size_of::<Globals>() as u64, usage: wgpu::BufferUsages::UNIFORM | wgpu::BufferUsages::COPY_DST, mapped_at_creation: false });
        let globals_bg = device.create_bind_group(&wgpu::BindGroupDescriptor { label: None, layout: &g_layout, entries: &[wgpu::BindGroupEntry { binding: 0, resource: globals_buf.as_entire_binding() }] });
        let sampler = device.create_sampler(&wgpu::SamplerDescriptor { mag_filter: wgpu::FilterMode::Linear, min_filter: wgpu::FilterMode::Linear, mipmap_filter: wgpu::FilterMode::Linear, address_mode_u: wgpu::AddressMode::ClampToEdge, address_mode_v: wgpu::AddressMode::ClampToEdge, anisotropy_clamp: 4, ..Default::default() });
        let attrs = wgpu::vertex_attr_array![0 => Float32x3, 1 => Float32x3, 2 => Float32x2, 3 => Float32x4];
        let vlayout = wgpu::VertexBufferLayout { array_stride: std::mem::size_of::<Vertex>() as u64, step_mode: wgpu::VertexStepMode::Vertex, attributes: &attrs };
        let ms = wgpu::MultisampleState { count: SAMPLES, mask: !0, alpha_to_coverage_enabled: false };
        let prim = wgpu::PrimitiveState { topology: wgpu::PrimitiveTopology::TriangleList, cull_mode: None, ..Default::default() };
        let make = |label: &str, vs: &str, fs: &str, bufs: &[wgpu::VertexBufferLayout], depth_write: bool, blend: Option<wgpu::BlendState>| {
            device.create_render_pipeline(&wgpu::RenderPipelineDescriptor {
                label: Some(label),
                layout: Some(&pl),
                vertex: wgpu::VertexState { module: &shader, entry_point: Some(vs), compilation_options: Default::default(), buffers: bufs },
                primitive: prim,
                depth_stencil: Some(wgpu::DepthStencilState { format: DEPTH, depth_write_enabled: depth_write, depth_compare: wgpu::CompareFunction::LessEqual, stencil: Default::default(), bias: Default::default() }),
                multisample: ms,
                fragment: Some(wgpu::FragmentState { module: &shader, entry_point: Some(fs), compilation_options: Default::default(), targets: &[Some(wgpu::ColorTargetState { format, blend, write_mask: wgpu::ColorWrites::ALL })] }),
                multiview: None,
                cache: None,
            })
        };
        let p_bg = make("bg", "vs_bg", "fs_bg", &[], false, None);
        let p_box = make("box", "vs", "fs", &[vlayout.clone()], true, None);
        let p_ref = make("ref", "vs", "fs_reflect", &[vlayout], false, Some(wgpu::BlendState::ALPHA_BLENDING));
        let vcap = 64 * 1024;
        let vbuf = device.create_buffer(&wgpu::BufferDescriptor { label: None, size: vcap, usage: wgpu::BufferUsages::VERTEX | wgpu::BufferUsages::COPY_DST, mapped_at_creation: false });
        let placeholder = {
            let tex = device.create_texture(&wgpu::TextureDescriptor { label: None, size: wgpu::Extent3d { width: 2, height: 2, depth_or_array_layers: 1 }, mip_level_count: 1, sample_count: 1, dimension: wgpu::TextureDimension::D2, format: wgpu::TextureFormat::Rgba8UnormSrgb, usage: wgpu::TextureUsages::TEXTURE_BINDING | wgpu::TextureUsages::COPY_DST, view_formats: &[] });
            let px: Vec<u8> = (0..4).flat_map(|_| [58u8, 64, 76, 255]).collect();
            queue.write_texture(wgpu::TexelCopyTextureInfo { texture: &tex, mip_level: 0, origin: wgpu::Origin3d::ZERO, aspect: wgpu::TextureAspect::All }, &px, wgpu::TexelCopyBufferLayout { offset: 0, bytes_per_row: Some(8), rows_per_image: Some(2) }, wgpu::Extent3d { width: 2, height: 2, depth_or_array_layers: 1 });
            let view = tex.create_view(&Default::default());
            device.create_bind_group(&wgpu::BindGroupDescriptor { label: None, layout: &tex_layout, entries: &[wgpu::BindGroupEntry { binding: 0, resource: wgpu::BindingResource::TextureView(&view) }, wgpu::BindGroupEntry { binding: 1, resource: wgpu::BindingResource::Sampler(&sampler) }] })
        };
        let mut s = Shelf {
            device, queue, format, w: 0, h: 0, msaa: None, depth: None, globals_buf, globals_bg, tex_layout, sampler, p_bg, p_box, p_ref, vbuf, vcap,
            boxes: Vec::new(), blank: placeholder, scroll: 0.0, target: 0.0, vel: 0.0, dragging: false, flip: 0.0, flip_to: 0.0, time: 0.0, intro: 0.0, launch: 0.0, launching: false, spin: 0.0, spin_to: 0.0, open: 0.0, insert: 0.0, opened: false,
        };
        s.resize(w, h);
        s
    }

    pub fn resize(&mut self, w: u32, h: u32) {
        let (w, h) = (w.max(1), h.max(1));
        self.w = w;
        self.h = h;
        let size = wgpu::Extent3d { width: w, height: h, depth_or_array_layers: 1 };
        let m = self.device.create_texture(&wgpu::TextureDescriptor { label: None, size, mip_level_count: 1, sample_count: SAMPLES, dimension: wgpu::TextureDimension::D2, format: self.format, usage: wgpu::TextureUsages::RENDER_ATTACHMENT, view_formats: &[] });
        self.msaa = Some(m.create_view(&Default::default()));
        let d = self.device.create_texture(&wgpu::TextureDescriptor { label: None, size, mip_level_count: 1, sample_count: SAMPLES, dimension: wgpu::TextureDimension::D2, format: DEPTH, usage: wgpu::TextureUsages::RENDER_ATTACHMENT, view_formats: &[] });
        self.depth = Some(d.create_view(&Default::default()));
    }

    fn upload(&self, data: &[u8], w: u32, h: u32) -> wgpu::BindGroup {
        let chain = mip_chain(data, w, h);
        let tex = self.device.create_texture(&wgpu::TextureDescriptor {
            label: None,
            size: wgpu::Extent3d { width: w, height: h, depth_or_array_layers: 1 },
            mip_level_count: chain.len() as u32,
            sample_count: 1,
            dimension: wgpu::TextureDimension::D2,
            format: wgpu::TextureFormat::Rgba8UnormSrgb,
            usage: wgpu::TextureUsages::TEXTURE_BINDING | wgpu::TextureUsages::COPY_DST,
            view_formats: &[],
        });
        for (i, (px, mw, mh)) in chain.iter().enumerate() {
            self.queue.write_texture(
                wgpu::TexelCopyTextureInfo { texture: &tex, mip_level: i as u32, origin: wgpu::Origin3d::ZERO, aspect: wgpu::TextureAspect::All },
                px,
                wgpu::TexelCopyBufferLayout { offset: 0, bytes_per_row: Some(mw * 4), rows_per_image: Some(*mh) },
                wgpu::Extent3d { width: *mw, height: *mh, depth_or_array_layers: 1 },
            );
        }
        let view = tex.create_view(&Default::default());
        self.device.create_bind_group(&wgpu::BindGroupDescriptor { label: None, layout: &self.tex_layout, entries: &[wgpu::BindGroupEntry { binding: 0, resource: wgpu::BindingResource::TextureView(&view) }, wgpu::BindGroupEntry { binding: 1, resource: wgpu::BindingResource::Sampler(&self.sampler) }] })
    }

    pub fn set_games(&mut self, games: Vec<GameBox>) {
        self.boxes = Vec::new();
        self.set_count(games.len());
        for (i, g) in games.into_iter().enumerate() { self.set_box(i, g); }
        self.intro = 0.0;
    }

    /// The number of boxes on the shelf; boxes whose pictures are not loaded stand as plain grey ones.
    pub fn set_count(&mut self, n: usize) {
        self.boxes.truncate(n);
        while self.boxes.len() < n { self.boxes.push(None); }
        let max = n.saturating_sub(1) as f32;
        self.scroll = self.scroll.clamp(0.0, max);
        self.target = self.target.clamp(0.0, max);
        self.intro = 0.0;
    }

    pub fn set_box(&mut self, i: usize, g: GameBox) {
        if i >= self.boxes.len() { return; }
        let front = self.upload(&g.front, g.fw, g.fh);
        let back = match &g.back {
            Some((d, w, h)) => self.upload(d, *w, *h),
            None => self.upload(&flat(g.side, 0.5), 2, 2),
        };
        let plain = self.upload(&flat(g.side, 1.0), 2, 2);
        self.boxes[i] = Some(GpuBox { front, back, plain, side: g.side, ratio: g.fw as f32 / g.fh.max(1) as f32 });
    }

    /// A box's pictures are given back (the memory of a shelf of hundreds of games is kept to a few at a time).
    pub fn clear_box(&mut self, i: usize) { if let Some(b) = self.boxes.get_mut(i) { *b = None; } }

    pub fn count(&self) -> usize {
        self.boxes.len()
    }
    pub fn selected(&self) -> usize {
        self.target.round().max(0.0) as usize
    }
    pub fn select(&mut self, i: usize) {
        self.target = (i as f32).clamp(0.0, self.boxes.len().saturating_sub(1) as f32);
        self.flip_to = 0.0;
        self.close_case();
    }
    pub fn flip(&mut self, back: bool) {
        self.flip_to = if back { 1.0 } else { 0.0 };
    }
    pub fn start_launch(&mut self) { self.launching = true; self.opened = true; self.flip_to = 0.0; self.spin_to = 0.0; }
    pub fn cancel_launch(&mut self) { self.launching = false; self.opened = false; }
    /** First press: the chosen box comes out alone and its case opens; the next press puts the disc in. */
    pub fn open_case(&mut self) { self.opened = true; self.flip_to = 0.0; self.spin_to = 0.0; }
    pub fn close_case(&mut self) { if !self.launching { self.opened = false; } }
    pub fn case_open(&self) -> bool { self.opened }
    /** Done once the box has come out, its lid opened and the disc gone into the console. */
    pub fn launch_done(&self) -> bool { self.launching && self.insert >= 1.0 }
    /** Turns the middle box about its upright axis by [d] (a drag), the turn stays until the shelf moves. */
    pub fn rotate(&mut self, d: f32) {
        if self.launching { return; }
        self.spin_to += d;
    }
    pub fn restart_intro(&mut self) { self.intro = 0.0; }
    pub fn flipped(&self) -> bool {
        self.flip_to > 0.5
    }
    pub fn drag(&mut self, di: f32) {
        self.dragging = true;
        let max = self.boxes.len().saturating_sub(1) as f32;
        self.scroll = (self.scroll - di).clamp(-0.35, max + 0.35);
        self.target = self.scroll;
        self.vel = 0.0;
        self.flip_to = 0.0;
        self.spin_to = 0.0;
        self.close_case();
    }
    pub fn release(&mut self, v: f32) {
        self.dragging = false;
        let max = self.boxes.len().saturating_sub(1) as f32;
        self.target = (self.scroll - v * 0.18).round().clamp(0.0, max);
    }

    pub fn update(&mut self, dt: f32) {
        let dt = dt.clamp(0.0, 0.05);
        self.time += dt;
        if !self.dragging {
            let k = 90.0f32;
            let c = 2.0 * k.sqrt();
            let a = k * (self.target - self.scroll) - c * self.vel;
            self.vel += a * dt;
            self.scroll += self.vel * dt;
        }
        self.intro = (self.intro + dt * 3.2).min(3.0);
        if self.opened || self.launching {
            self.launch = (self.launch + dt * 6.0).min(1.0);
            if self.launch >= 1.0 { self.open = (self.open + dt * 2.2).min(1.0); }
        } else {
            self.launch = (self.launch - dt * 4.0).max(0.0);
            self.open = (self.open - dt * 3.0).max(0.0);
        }
        if self.launching && self.open >= 1.0 { self.insert = (self.insert + dt * 1.4).min(1.0); } else if !self.launching { self.insert = (self.insert - dt * 6.0).max(0.0); }
        self.spin += (self.spin_to - self.spin) * (1.0 - (-10.0 * dt).exp());
        let kf = 14.0;
        self.flip += (self.flip_to - self.flip) * (1.0 - (-kf * dt).exp());
    }

    pub fn render(&mut self, view: &wgpu::TextureView) {
        let aspect = self.w as f32 / self.h as f32;
        let eye = Vec3::new(0.0, 0.35, 5.5);
        let proj = Mat4::perspective_rh(40f32.to_radians(), aspect, 0.5, 40.0);
        let viewm = Mat4::look_at_rh(eye, Vec3::new(0.0, 0.1, 0.0), Vec3::Y);
        let floor = -0.72f32;
        let g = Globals { vp: (proj * viewm).to_cols_array_2d(), eye: [eye.x, eye.y, eye.z, 1.0], time: [self.time, floor, aspect, 0.0] };
        self.queue.write_buffer(&self.globals_buf, 0, bytemuck::bytes_of(&g));

        let mut verts: Vec<Vertex> = Vec::new();
        let mut draws: Vec<(usize, u8, std::ops::Range<u32>, bool)> = Vec::new(); // (box, part, range, mirrored)
        for mirrored in [true, false] {
            for (i, ob) in self.boxes.iter().enumerate() {
                let (side, ratio) = ob.as_ref().map(|b| (b.side, b.ratio)).unwrap_or(([0.23, 0.25, 0.30], 0.7));
                let o = i as f32 - self.scroll;
                if o.abs() > 5.0 || (self.open > 0.97 && i != self.selected()) {
                    continue;
                }
                let m = box_matrix(o, self.flip, ratio, i, self.time, self.intro, self.launch, self.vel, self.spin, self.open, i == self.selected());
                let parts = box_parts(side, if mirrored { floor } else { f32::NAN });
                let sel = i == self.selected();
                for (part, mesh) in parts.into_iter().enumerate() {
                    let start = verts.len() as u32;
                    // the lid (the front picture) of the chosen box swings open on its spine
                    let lid = if sel && part == 0 && self.open > 0.0 { m * lid_hinge(self.open) } else { m };
                    for v in mesh {
                        let mut p = lid.transform_point3(Vec3::from(v.pos));
                        let mut n = m.transform_vector3(Vec3::from(v.normal)).normalize_or_zero();
                        if mirrored {
                            p.y = 2.0 * floor - p.y;
                            n.y = -n.y;
                        }
                        verts.push(Vertex { pos: p.to_array(), normal: n.to_array(), uv: v.uv, tint: v.tint });
                    }
                    draws.push((i, part as u8, start..verts.len() as u32, mirrored));
                }
                if sel && self.open > 0.0 {
                    let start = verts.len() as u32;
                    for (mm, mesh) in case_extras(m, self.open, self.insert) {
                        for v in mesh {
                            let mut p = mm.transform_point3(Vec3::from(v.pos));
                            let mut n = mm.transform_vector3(Vec3::from(v.normal)).normalize_or_zero();
                            if mirrored { p.y = 2.0 * floor - p.y; n.y = -n.y; }
                            verts.push(Vertex { pos: p.to_array(), normal: n.to_array(), uv: v.uv, tint: v.tint });
                        }
                    }
                    draws.push((i, 2, start..verts.len() as u32, mirrored));
                }
            }
        }
        let need = (verts.len() * std::mem::size_of::<Vertex>()) as u64;
        if need > self.vcap {
            self.vcap = need.next_power_of_two();
            self.vbuf = self.device.create_buffer(&wgpu::BufferDescriptor { label: None, size: self.vcap, usage: wgpu::BufferUsages::VERTEX | wgpu::BufferUsages::COPY_DST, mapped_at_creation: false });
        }
        if !verts.is_empty() {
            self.queue.write_buffer(&self.vbuf, 0, bytemuck::cast_slice(&verts));
        }

        let mut enc = self.device.create_command_encoder(&Default::default());
        {
            let mut pass = enc.begin_render_pass(&wgpu::RenderPassDescriptor {
                label: None,
                color_attachments: &[Some(wgpu::RenderPassColorAttachment { view: self.msaa.as_ref().unwrap(), resolve_target: Some(view), ops: wgpu::Operations { load: wgpu::LoadOp::Clear(wgpu::Color::BLACK), store: wgpu::StoreOp::Discard }})],
                depth_stencil_attachment: Some(wgpu::RenderPassDepthStencilAttachment { view: self.depth.as_ref().unwrap(), depth_ops: Some(wgpu::Operations { load: wgpu::LoadOp::Clear(1.0), store: wgpu::StoreOp::Discard }), stencil_ops: None }),
                timestamp_writes: None,
                occlusion_query_set: None,
            });
            {
                pass.set_pipeline(&self.p_bg);
                pass.set_bind_group(0, &self.globals_bg, &[]);
                pass.set_bind_group(1, &self.blank, &[]);
                pass.draw(0..3, 0..1);
            }
            pass.set_vertex_buffer(0, self.vbuf.slice(..));
            for pass_mirrored in [true, false] {
                pass.set_pipeline(if pass_mirrored { &self.p_ref } else { &self.p_box });
                pass.set_bind_group(0, &self.globals_bg, &[]);
                for (i, part, range, mirrored) in &draws {
                    if *mirrored != pass_mirrored {
                        continue;
                    }
                    let bg = match &self.boxes[*i] { Some(b) => match part { 0 => &b.front, 1 => &b.back, _ => &b.plain }, None => &self.blank };
                    pass.set_bind_group(1, bg, &[]);
                    pass.draw(range.clone(), 0..1);
                }
            }
        }
        self.queue.submit(Some(enc.finish()));
    }
}

fn flat(c: [f32; 3], k: f32) -> Vec<u8> {
    let px = [(c[0] * 255.0 * k) as u8, (c[1] * 255.0 * k) as u8, (c[2] * 255.0 * k) as u8, 255];
    (0..4).flat_map(|_| px).collect()
}

fn box_matrix(o: f32, flip: f32, ratio: f32, index: usize, time: f32, intro: f32, launch: f32, vel: f32, spin: f32, open: f32, chosen: bool) -> Mat4 {
    let ax = o.abs();
    let sign = if o < 0.0 { -1.0 } else { 1.0 };
    let x = sign * if ax <= 1.0 { ax * 0.8 } else { 0.8 + (ax - 1.0) * 0.4 };
    let z = -ax.min(1.0) * 0.8 - (ax - 1.0).max(0.0) * 0.3;
    let tilt = (-vel * 0.045).clamp(-0.35, 0.35);
    let yaw = -sign * ax.min(1.0) * 0.8 + tilt;
    let sc = 1.0 - 0.12 * ax.min(1.0);
    let centre = (1.0 - ax.min(1.0)).max(0.0);
    let flipa = flip * std::f32::consts::PI * centre;
    let w = (ratio * 1.4).clamp(0.9, 1.6);
    let _ = w;
    // the middle box floats a little, and leans with the swipe
    let bob = (time * 1.6 + index as f32).sin() * 0.018 * centre;
    let sway = (time * 1.1).sin() * 0.03 * centre;
    // coming in: each box rises into place a moment after the one before it
    let k = ((intro - index.min(12) as f32 * 0.04) / 1.0).clamp(0.0, 1.0);
    let e = 1.0 - (1.0 - k).powi(3);
    let (dx, dy, dz, isc) = ((1.0 - e) * 1.6, (1.0 - e) * -0.5, (1.0 - e) * -1.2, 0.7 + 0.3 * e);
    // launching: the middle box leaves the shelf towards the camera and grows
    let la = launch * launch * (3.0 - 2.0 * launch);
    // then it rises a little and turns a quarter towards the right so the opened lid and the disc are seen, the console waits below
    let op = open * open * (3.0 - 2.0 * open);
    let lz = la * (1.2 - op * 0.9) * centre; let ls = 1.0 + la * 0.2 * centre - op * 0.3 * centre; let ly = (la * 0.1 + op * 0.42) * centre;
    let lx = op * 0.32 * centre;
    let turn = -op * 0.5 * centre;
    // while a case is open the other boxes slide away to the sides and shrink, only the chosen one stays
    let (hx, hs) = if chosen { (0.0, 1.0) } else { (sign * op * 1.8, 1.0 - op) };
    let (x, sc) = (x + hx, sc * hs.max(0.001));
    Mat4::from_translation(Vec3::new(x + dx + lx, bob + dy + ly, z + dz + lz)) * Mat4::from_rotation_y(yaw + flipa + sway + spin * centre + turn) * Mat4::from_scale(Vec3::splat(sc * isc * ls))
}
fn box_parts(side: [f32; 3], _mirror_floor: f32) -> [Vec<Vertex>; 3] {
    let (hw, hh, hd) = (0.5f32, 0.7f32, 0.045f32);
    let tex = |n: [f32; 3], a: [f32; 3], b: [f32; 3], c: [f32; 3], d: [f32; 3]| -> Vec<Vertex> {
        let t = [1.0, 1.0, 1.0, 1.0];
        let v = |p: [f32; 3], uv: [f32; 2]| Vertex { pos: p, normal: n, uv, tint: t };
        vec![v(a, [0.0, 1.0]), v(b, [1.0, 1.0]), v(c, [1.0, 0.0]), v(a, [0.0, 1.0]), v(c, [1.0, 0.0]), v(d, [0.0, 0.0])]
    };
    let front = tex([0.0, 0.0, 1.0], [-hw, -hh, hd], [hw, -hh, hd], [hw, hh, hd], [-hw, hh, hd]);
    let back = tex([0.0, 0.0, -1.0], [hw, -hh, -hd], [-hw, -hh, -hd], [-hw, hh, -hd], [hw, hh, -hd]);
    let col = |k: f32| [side[0] * k, side[1] * k, side[2] * k, 0.0];
    let flat_q = |n: [f32; 3], a: [f32; 3], b: [f32; 3], c: [f32; 3], d: [f32; 3], k: f32| -> Vec<Vertex> {
        let v = |p: [f32; 3]| Vertex { pos: p, normal: n, uv: [0.5, 0.5], tint: col(k) };
        vec![v(a), v(b), v(c), v(a), v(c), v(d)]
    };
    let mut sides = Vec::new();
    sides.extend(flat_q([-1.0, 0.0, 0.0], [-hw, -hh, -hd], [-hw, -hh, hd], [-hw, hh, hd], [-hw, hh, -hd], 0.95)); // the spine
    sides.extend(flat_q([1.0, 0.0, 0.0], [hw, -hh, hd], [hw, -hh, -hd], [hw, hh, -hd], [hw, hh, hd], 0.7));
    sides.extend(flat_q([0.0, 1.0, 0.0], [-hw, hh, hd], [hw, hh, hd], [hw, hh, -hd], [-hw, hh, -hd], 0.8));
    sides.extend(flat_q([0.0, -1.0, 0.0], [-hw, -hh, -hd], [hw, -hh, -hd], [hw, -hh, hd], [-hw, -hh, hd], 0.5));
    [front, back, sides]
}


const HW: f32 = 0.5;
const HH: f32 = 0.7;
const HD: f32 = 0.045;

/// The lid turns about the spine edge (left, front) by up to ~110 degrees.
fn lid_hinge(open: f32) -> Mat4 {
    let a = open * open * (3.0 - 2.0 * open) * 1.95;
    Mat4::from_translation(Vec3::new(-HW, 0.0, HD)) * Mat4::from_rotation_y(-a) * Mat4::from_translation(Vec3::new(HW, 0.0, -HD))
}

fn flat_quad(n: [f32; 3], a: [f32; 3], b: [f32; 3], c: [f32; 3], d: [f32; 3], col: [f32; 3]) -> Vec<Vertex> {
    let v = |p: [f32; 3]| Vertex { pos: p, normal: n, uv: [0.5, 0.5], tint: [col[0], col[1], col[2], 0.0] };
    vec![v(a), v(b), v(c), v(a), v(c), v(d)]
}

/// A flat ring (or disc when inner = 0) in the XY plane facing +Z.
fn ring(r0: f32, r1: f32, z: f32, col: [f32; 3]) -> Vec<Vertex> {
    let mut out = Vec::new();
    let segs = 40;
    let v = |x: f32, y: f32| Vertex { pos: [x, y, z], normal: [0.0, 0.0, 1.0], uv: [0.5, 0.5], tint: [col[0], col[1], col[2], 0.0] };
    for k in 0..segs {
        let a0 = k as f32 / segs as f32 * std::f32::consts::TAU;
        let a1 = (k + 1) as f32 / segs as f32 * std::f32::consts::TAU;
        let (s0, c0, s1, c1) = (a0.sin(), a0.cos(), a1.sin(), a1.cos());
        // a slight shimmer across the disc, as light catches the tracks
        let sh = 0.85 + 0.15 * (a0 * 3.0).sin();
        let col2 = [col[0] * sh, col[1] * sh, col[2] * sh];
        let w = |x: f32, y: f32| Vertex { tint: [col2[0], col2[1], col2[2], 0.0], ..v(x, y) };
        out.extend([w(c0 * r0, s0 * r0), w(c0 * r1, s0 * r1), w(c1 * r1, s1 * r1), w(c0 * r0, s0 * r0), w(c1 * r1, s1 * r1), w(c1 * r0, s1 * r0)]);
    }
    out
}

/// A closed box from (x0,y0,z0) to (x1,y1,z1) with one colour and simple shading per face.
fn cuboid(lo: [f32; 3], hi: [f32; 3], col: [f32; 3]) -> Vec<Vertex> {
    let [x0, y0, z0] = lo;
    let [x1, y1, z1] = hi;
    let k = |f: f32| [col[0] * f, col[1] * f, col[2] * f];
    let mut v = Vec::new();
    v.extend(flat_quad([0.0, 0.0, 1.0], [x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1], k(0.9)));
    v.extend(flat_quad([0.0, 0.0, -1.0], [x1, y0, z0], [x0, y0, z0], [x0, y1, z0], [x1, y1, z0], k(0.6)));
    v.extend(flat_quad([-1.0, 0.0, 0.0], [x0, y0, z0], [x0, y0, z1], [x0, y1, z1], [x0, y1, z0], k(0.75)));
    v.extend(flat_quad([1.0, 0.0, 0.0], [x1, y0, z1], [x1, y0, z0], [x1, y1, z0], [x1, y1, z1], k(0.75)));
    v.extend(flat_quad([0.0, 1.0, 0.0], [x0, y1, z1], [x1, y1, z1], [x1, y1, z0], [x0, y1, z0], k(1.0)));
    v.extend(flat_quad([0.0, -1.0, 0.0], [x0, y0, z0], [x1, y0, z0], [x1, y0, z1], [x0, y0, z1], k(0.5)));
    v
}

/// What is seen once the chosen box opens: the inside of the case and of the lid, the disc, and the console it goes into.
/// Each mesh comes with its own matrix (box space for the case, world space for the moving disc and the console).
fn case_extras(m: Mat4, open: f32, insert: f32) -> Vec<(Mat4, Vec<Vertex>)> {
    let mut out = Vec::new();
    let tray = [0.025, 0.025, 0.03];
    // the tray inside the case, just behind where the lid was
    out.push((m, flat_quad([0.0, 0.0, 1.0], [-HW + 0.02, -HH + 0.02, HD - 0.012], [HW - 0.02, -HH + 0.02, HD - 0.012], [HW - 0.02, HH - 0.02, HD - 0.012], [-HW + 0.02, HH - 0.02, HD - 0.012], tray)));
    // the inside of the lid (a plain sleeve, not the cover printed backwards)
    let li = m * lid_hinge(open);
    out.push((li, flat_quad([0.0, 0.0, -1.0], [HW - 0.02, -HH + 0.02, HD - 0.004], [-HW + 0.02, -HH + 0.02, HD - 0.004], [-HW + 0.02, HH - 0.02, HD - 0.004], [HW - 0.02, HH - 0.02, HD - 0.004], [0.86, 0.86, 0.9])));
    // the hub that holds the disc
    out.push((m, ring(0.0, 0.07, HD - 0.010, [0.22, 0.22, 0.25])));

    // the disc: sits on the hub, then leaves the case, lies flat and drops into the console
    let ins = insert * insert * (3.0 - 2.0 * insert);
    let home = m * Mat4::from_translation(Vec3::new(0.0, 0.0, HD - 0.006));
    let console_top = Vec3::new(0.0, -0.53, 1.75);
    let up = (ins / 0.55).min(1.0);
    let down = ((ins - 0.55) / 0.45).clamp(0.0, 1.0);
    let start = home.transform_point3(Vec3::ZERO);
    let above = console_top + Vec3::new(0.0, 0.32, 0.0);
    let mut pos = start.lerp(above, up);
    pos = pos.lerp(console_top - Vec3::new(0.0, 0.08, 0.0), down);
    let (_, rot, _) = home.to_scale_rotation_translation();
    let flat = Quat::from_rotation_x(-std::f32::consts::FRAC_PI_2);
    let spin = Quat::from_rotation_z(ins * 9.0);
    let q = rot.slerp(flat, up) * spin;
    let scale = home.to_scale_rotation_translation().0.x * (1.0 - 0.25 * up);
    let dm = Mat4::from_scale_rotation_translation(Vec3::splat(scale), q, pos);
    if down < 0.97 {
    out.push((dm, ring(0.07, 0.40, 0.0, [0.80, 0.82, 0.86])));
    out.push((dm, ring(0.40, 0.42, 0.0, [0.55, 0.57, 0.62])));
    out.push((dm, ring(0.0, 0.07, 0.001, [0.15, 0.15, 0.17])));
    // the same disc seen from below, so a flat disc is not invisible
    out.push((dm * Mat4::from_rotation_y(std::f32::consts::PI), ring(0.07, 0.42, 0.0, [0.65, 0.67, 0.72])));
    }

    // the console rises out of the floor under the box
    let c = (open * 1.4).min(1.0);
    let c = c * c * (3.0 - 2.0 * c);
    let cm = Mat4::from_translation(console_top + Vec3::new(0.0, -(1.0 - c) * 0.35, 0.0)) * Mat4::from_scale(Vec3::new(1.0, c.max(0.01), 1.0));
    out.push((cm, cuboid([-0.62, -0.19, -0.32], [0.62, 0.0, 0.32], [0.04, 0.04, 0.05])));
    // the slot and the power light (lights up once the disc is in)
    out.push((cm, flat_quad([0.0, 1.0, 0.0], [-0.30, 0.002, 0.05], [0.30, 0.002, 0.05], [0.30, 0.002, -0.05], [-0.30, 0.002, -0.05], [0.02, 0.02, 0.03])));
    let lit = if insert >= 0.98 { [0.25, 0.95, 0.55] } else { [0.18, 0.22, 0.2] };
    out.push((cm, flat_quad([0.0, 0.0, 1.0], [0.42, -0.12, 0.322], [0.54, -0.12, 0.322], [0.54, -0.08, 0.322], [0.42, -0.08, 0.322], lit)));
    out
}
