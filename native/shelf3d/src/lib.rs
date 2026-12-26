
use bytemuck::{Pod, Zeroable};
use glam::{Mat4, Quat, Vec3};
use std::sync::Arc;

#[cfg(target_os = "android")]
mod android;
#[cfg(target_os = "android")]
mod jni_guard;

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
    room: [f32; 4],
    accent: [f32; 4],
}

/// How the shelf looks: the backdrop (0 waves, 1 the hacker's room, 2 gallery, 3 space, 4 black), the shelf (0 none, 1 wood, 2 glass, 3 metal, 4 stone),
/// the lights (0 even, 1 cinema, 2 neon, 3 warm), how the boxes stand (0 fanned, 1 spines out, 2 in a ring, 3 facing you), the light setting for weak phones, the accent colour.
#[derive(Clone, Copy, PartialEq)]
pub struct Room { pub back: u8, pub shelf: u8, pub light: u8, pub stand: u8, pub lite: bool, pub accent: [f32; 3] }
impl Default for Room { fn default() -> Self { Room { back: 0, shelf: 0, light: 0, stand: 0, lite: false, accent: [0.13, 0.42, 0.94] } } }

struct GpuBox {
    front: wgpu::BindGroup,
    back: wgpu::BindGroup,
    plain: wgpu::BindGroup,
    side: [f32; 3],
    ratio: f32, // width / height of the front picture
    spine: f32, // where the spine starts in the back picture (1: it has none)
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
    p_glass: wgpu::RenderPipeline,
    pl: wgpu::PipelineLayout,
    shader: wgpu::ShaderModule,
    samples: u32, smooth: bool,
    room: Room,
    stand: f32,
    stand_from: u8,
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
    /// The game whose disc stayed in the console, and how far it has come out again (it leaves before another goes in).
    inside: Option<usize>,
    eject: f32,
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

type Pipes = (wgpu::RenderPipeline, wgpu::RenderPipeline, wgpu::RenderPipeline, wgpu::RenderPipeline);
fn pipelines(device: &wgpu::Device, shader: &wgpu::ShaderModule, pl: &wgpu::PipelineLayout, format: wgpu::TextureFormat, samples: u32) -> Pipes {
    let attrs = wgpu::vertex_attr_array![0 => Float32x3, 1 => Float32x3, 2 => Float32x2, 3 => Float32x4];
    let vlayout = wgpu::VertexBufferLayout { array_stride: std::mem::size_of::<Vertex>() as u64, step_mode: wgpu::VertexStepMode::Vertex, attributes: &attrs };
    let ms = wgpu::MultisampleState { count: samples, mask: !0, alpha_to_coverage_enabled: false };
    let prim = wgpu::PrimitiveState { topology: wgpu::PrimitiveTopology::TriangleList, cull_mode: None, ..Default::default() };
    let make = |label: &str, vs: &str, fs: &str, bufs: &[wgpu::VertexBufferLayout], depth_write: bool, blend: Option<wgpu::BlendState>| {
        device.create_render_pipeline(&wgpu::RenderPipelineDescriptor {
            label: Some(label),
            layout: Some(pl),
            vertex: wgpu::VertexState { module: shader, entry_point: Some(vs), compilation_options: Default::default(), buffers: bufs },
            primitive: prim,
            depth_stencil: Some(wgpu::DepthStencilState { format: DEPTH, depth_write_enabled: depth_write, depth_compare: wgpu::CompareFunction::LessEqual, stencil: Default::default(), bias: Default::default() }),
            multisample: ms,
            fragment: Some(wgpu::FragmentState { module: shader, entry_point: Some(fs), compilation_options: Default::default(), targets: &[Some(wgpu::ColorTargetState { format, blend, write_mask: wgpu::ColorWrites::ALL })] }),
            multiview: None,
            cache: None,
        })
    };
    let p_bg = make("bg", "vs_bg", "fs_bg", &[], false, None);
    let p_box = make("box", "vs", "fs", &[vlayout.clone()], true, None);
    let p_ref = make("ref", "vs", "fs_reflect", &[vlayout.clone()], false, Some(wgpu::BlendState::ALPHA_BLENDING));
    let p_glass = make("glass", "vs", "fs_glass", &[vlayout], false, Some(wgpu::BlendState::ALPHA_BLENDING));
    (p_bg, p_box, p_ref, p_glass)
}

impl Shelf {
    pub fn new(device: Arc<wgpu::Device>, queue: Arc<wgpu::Queue>, format: wgpu::TextureFormat, w: u32, h: u32, smooth: bool) -> Shelf {
        let samples = if smooth { 4 } else { 1 };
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
        let (p_bg, p_box, p_ref, p_glass) = pipelines(&device, &shader, &pl, format, samples);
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
            device, queue, format, w: 0, h: 0, msaa: None, depth: None, globals_buf, globals_bg, tex_layout, sampler, p_bg, p_box, p_ref, p_glass, pl, shader, samples, smooth, room: Room::default(), stand: 1.0, stand_from: 0, vbuf, vcap,
            boxes: Vec::new(), blank: placeholder, scroll: 0.0, target: 0.0, vel: 0.0, dragging: false, flip: 0.0, flip_to: 0.0, time: 0.0, intro: 0.0, launch: 0.0, launching: false, spin: 0.0, spin_to: 0.0, open: 0.0, insert: 0.0, opened: false, inside: None, eject: 0.0,
        };
        s.resize(w, h);
        s
    }

    /// Another look for the room; the boxes glide to their new places. The light setting draws without smoothing, mirrors and shadows.
    pub fn set_room(&mut self, r: Room) {
        if r.stand != self.room.stand { self.stand_from = self.room.stand; self.stand = 0.0; }
        let samples = if r.lite || !self.smooth { 1 } else { 4 };
        self.room = r;
        if samples != self.samples {
            self.samples = samples;
            let (a, b, c, d) = pipelines(&self.device, &self.shader, &self.pl, self.format, samples);
            self.p_bg = a; self.p_box = b; self.p_ref = c; self.p_glass = d;
            self.resize(self.w, self.h);
        }
    }

    pub fn resize(&mut self, w: u32, h: u32) {
        let (w, h) = (w.max(1), h.max(1));
        self.w = w;
        self.h = h;
        let size = wgpu::Extent3d { width: w, height: h, depth_or_array_layers: 1 };
        let m = self.device.create_texture(&wgpu::TextureDescriptor { label: None, size, mip_level_count: 1, sample_count: self.samples, dimension: wgpu::TextureDimension::D2, format: self.format, usage: wgpu::TextureUsages::RENDER_ATTACHMENT, view_formats: &[] });
        self.msaa = Some(m.create_view(&Default::default()));
        let d = self.device.create_texture(&wgpu::TextureDescriptor { label: None, size, mip_level_count: 1, sample_count: self.samples, dimension: wgpu::TextureDimension::D2, format: DEPTH, usage: wgpu::TextureUsages::RENDER_ATTACHMENT, view_formats: &[] });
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
        self.boxes = Vec::new(); self.inside = None; self.eject = 0.0;
        self.set_count(games.len());
        for (i, g) in games.into_iter().enumerate() { self.set_box(i, g); }
        self.intro = 0.0;
    }

    /// The number of boxes on the shelf; boxes whose pictures are not loaded stand as plain grey ones.
    pub fn set_count(&mut self, n: usize) {
        self.inside = None; self.eject = 0.0;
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
        let ratio = g.fw as f32 / g.fh.max(1) as f32;
        // a back picture wider than the front carries the spine at its right end
        let spine = match &g.back { Some((_, w, h)) if *w as f32 / (*h).max(1) as f32 > ratio * 1.05 => ratio * *h as f32 / *w as f32, _ => 1.0 };
        let plain = self.upload(&flat(g.side, 1.0), 2, 2);
        self.boxes[i] = Some(GpuBox { front, back, plain, side: g.side, ratio, spine });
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
    pub fn cancel_launch(&mut self) { if self.insert > IN_SLOT { self.inside = Some(self.selected()); self.insert = 0.0; } self.eject = 0.0; self.launching = false; self.opened = false; }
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
        self.stand = (self.stand + dt * 1.8).min(1.0);
        self.intro = (self.intro + dt * 3.2).min(3.0);
        if self.opened || self.launching {
            self.launch = (self.launch + dt * 6.0).min(1.0);
            if self.launch >= 1.0 { self.open = (self.open + dt * 2.2).min(1.0); }
        } else {
            self.launch = (self.launch - dt * 4.0).max(0.0);
            self.open = (self.open - dt * 3.0).max(0.0);
        }
        if self.launching && self.open >= 1.0 {
            match self.inside {
                Some(j) if j != self.selected() => { self.eject += dt * 1.05; if self.eject >= 1.0 { self.inside = None; self.eject = 0.0; } }
                Some(_) => { self.inside = None; self.insert = IN_SLOT; }
                None => self.insert = (self.insert + dt * 0.52).min(1.0),
            }
        } else if !self.launching { self.insert = (self.insert - dt * 6.0).max(0.0); }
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
        let g = Globals { vp: (proj * viewm).to_cols_array_2d(), eye: [eye.x, eye.y, eye.z, 1.0], time: [self.time, floor, aspect, (((self.insert - IN_SLOT) / 0.12).clamp(0.0, 1.0) * (0.75 + 0.25 * (self.time * 9.0).sin()))], room: [self.room.back as f32, self.room.shelf as f32, self.room.light as f32, if self.room.lite { 1.0 } else { 0.0 }], accent: [self.room.accent[0], self.room.accent[1], self.room.accent[2], 1.0] };
        self.queue.write_buffer(&self.globals_buf, 0, bytemuck::bytes_of(&g));

        let mut verts: Vec<Vertex> = Vec::new();
        let mut draws: Vec<(usize, u8, std::ops::Range<u32>, bool)> = Vec::new(); // (box, part, range, mirrored)
        let lite = self.room.lite;
        for mirrored in [true, false] {
            if mirrored && lite { continue; }
            for (i, ob) in self.boxes.iter().enumerate() {
                let (side, ratio, spine) = ob.as_ref().map(|b| (b.side, b.ratio, b.spine)).unwrap_or(([0.23, 0.25, 0.30], 0.7, 1.0));
                let o = i as f32 - self.scroll;
                if o.abs() > if self.room.stand == 1 { 9.0 } else { 5.0 } || (self.open > 0.97 && i != self.selected()) {
                    continue;
                }
                let at = |stand: u8| box_matrix(o, self.flip, ratio, i, self.time, self.intro, self.launch, self.vel, self.spin, self.open, i == self.selected(), stand);
                let mut m = at(self.room.stand);
                if self.stand < 1.0 {
                    let k = self.stand * self.stand * (3.0 - 2.0 * self.stand);
                    let (s0, q0, t0) = at(self.stand_from).to_scale_rotation_translation(); let (s1, q1, t1) = m.to_scale_rotation_translation();
                    m = Mat4::from_scale_rotation_translation(s0.lerp(s1, k), q0.slerp(q1, k), t0.lerp(t1, k));
                }
                let parts = box_parts(side, spine);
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
                    let mut start = verts.len() as u32;
                    for (mm, mesh, art) in case_extras(m, self.open, self.insert, self.selected(), self.inside, self.eject, self.time, lite, aspect) {
                        if art.is_some() && verts.len() as u32 > start { draws.push((i, 2, start..verts.len() as u32, mirrored)); start = verts.len() as u32; }
                        for v in mesh {
                            let mut p = mm.transform_point3(Vec3::from(v.pos));
                            let mut n = mm.transform_vector3(Vec3::from(v.normal)).normalize_or_zero();
                            if mirrored { p.y = 2.0 * floor - p.y; n.y = -n.y; }
                            verts.push(Vertex { pos: p.to_array(), normal: n.to_array(), uv: v.uv, tint: v.tint });
                        }
                        // the print on a disc is its game's cover
                        if let Some(j) = art { draws.push((j, 0, start..verts.len() as u32, mirrored)); start = verts.len() as u32; }
                    }
                    draws.push((i, 2, start..verts.len() as u32, mirrored));
                }
            }
        }
        // the furniture: solid parts, then what is seen through (the shadows under the boxes, the panes)
        let hide = 1.0 - (self.open * 1.6).min(1.0);
        let start = verts.len() as u32;
        if hide > 0.0 { for mut v in furniture(self.room, floor, aspect) { v.pos[1] -= (1.0 - hide) * 2.6; verts.push(v); } }
        let solid = start..verts.len() as u32;
        let start = verts.len() as u32;
        if hide > 0.0 { for mut v in panes(self.room, floor, aspect) { v.pos[1] -= (1.0 - hide) * 2.6; verts.push(v); } }
        let top = start..verts.len() as u32;
        let start = verts.len() as u32;
        if !lite {
            for i in 0..self.boxes.len() {
                let o = i as f32 - self.scroll;
                if o.abs() > 5.0 || self.open > 0.6 { continue; }
                let m = box_matrix(o, self.flip, 0.7, i, 0.0, self.intro, self.launch, self.vel, self.spin, self.open, i == self.selected(), self.room.stand);
                let k = 0.62 * (1.0 - self.launch * 0.7);
                let mut q = flat_quad([0.0, 1.0, 0.0], [-0.72, 0.0, 0.20], [0.72, 0.0, 0.20], [0.72, 0.0, -0.20], [-0.72, 0.0, -0.20], [0.0, 0.0, 0.0]);
                for (n, v) in q.iter_mut().enumerate() {
                    let p = m.transform_point3(Vec3::from(v.pos));
                    v.pos = [p.x, floor + 0.003 + 0.0004 * i as f32, p.z];
                    v.uv = [[0.0, 1.0], [1.0, 1.0], [1.0, 0.0], [0.0, 1.0], [1.0, 0.0], [0.0, 0.0]][n];
                    v.tint[3] = 6.0 + k;
                }
                verts.extend(q);
            }
        }
        let shadows = start..verts.len() as u32;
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
                color_attachments: &[Some(wgpu::RenderPassColorAttachment { view: if self.samples == 1 { view } else { self.msaa.as_ref().unwrap() }, resolve_target: if self.samples == 1 { None } else { Some(view) }, ops: wgpu::Operations { load: wgpu::LoadOp::Clear(wgpu::Color::BLACK), store: if self.samples == 1 { wgpu::StoreOp::Store } else { wgpu::StoreOp::Discard } }})],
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
            let piece = |pass: &mut wgpu::RenderPass, p: &wgpu::RenderPipeline, r: &std::ops::Range<u32>| if !r.is_empty() {
                pass.set_pipeline(p);
                pass.set_bind_group(0, &self.globals_bg, &[]);
                pass.set_bind_group(1, &self.blank, &[]);
                pass.draw(r.clone(), 0..1);
            };
            for pass_mirrored in [true, false] {
                if !pass_mirrored { piece(&mut pass, &self.p_box, &solid); piece(&mut pass, &self.p_glass, &top); piece(&mut pass, &self.p_glass, &shadows); }
                pass.set_pipeline(if pass_mirrored { &self.p_ref } else { &self.p_box });
                pass.set_bind_group(0, &self.globals_bg, &[]);
                for (i, part, range, mirrored) in &draws {
                    if *mirrored != pass_mirrored {
                        continue;
                    }
                    let bg = match &self.boxes[*i] { Some(b) => match part { 0 => &b.front, 1 | 3 => &b.back, _ => &b.plain }, None => &self.blank };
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

fn box_matrix(o: f32, flip: f32, ratio: f32, index: usize, time: f32, intro: f32, launch: f32, vel: f32, spin: f32, open: f32, chosen: bool, stand: u8) -> Mat4 {
    let ax = o.abs();
    let sign = if o < 0.0 { -1.0 } else { 1.0 };
    let x = sign * if ax <= 1.0 { ax * 0.8 } else { 0.8 + (ax - 1.0) * 0.4 };
    let z = -ax.min(1.0) * 0.8 - (ax - 1.0).max(0.0) * 0.3;
    let tilt = (-vel * 0.045).clamp(-0.35, 0.35);
    let yaw = -sign * ax.min(1.0) * 0.8 + tilt;
    let sc = 1.0 - 0.12 * ax.min(1.0);
    let far = (ax - 1.0).max(0.0);
    let (x, z, yaw) = match stand {
        // spines out, close together like books on a shelf
        1 => (sign * if ax <= 1.0 { ax * 0.74 } else { 0.74 + far * 0.17 }, -ax.min(1.0) * 0.62, ax.min(1.0) * 1.36 + tilt),
        // a ring that turns round the viewer's middle
        2 => { let a = (o * 0.62).clamp(-2.4, 2.4); (a.sin() * 1.35, (a.cos() - 1.0) * 1.35, a * 0.9 + tilt) }
        // all facing you, side by side
        3 => (sign * if ax <= 1.0 { ax * 1.02 } else { 1.02 + far * 0.92 }, -ax.min(1.0) * 0.55, tilt),
        _ => (x, z, yaw),
    };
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
/// The case: the printed front with its bevelled plastic rim (0), the back (1), the plastic edges (2) and the printed spine (3).
fn box_parts(side: [f32; 3], spine: f32) -> [Vec<Vertex>; 4] {
    let (hw, hh, hd) = (HW, HH, HD);
    let e = 0.013f32;
    let tex = |n: [f32; 3], a: [f32; 3], b: [f32; 3], c: [f32; 3], d: [f32; 3], u0: f32, u1: f32| -> Vec<Vertex> {
        let v = |p: [f32; 3], uv: [f32; 2]| Vertex { pos: p, normal: n, uv, tint: [1.0, 1.0, 1.0, 1.0] };
        vec![v(a, [u0, 1.0]), v(b, [u1, 1.0]), v(c, [u1, 0.0]), v(a, [u0, 1.0]), v(c, [u1, 0.0]), v(d, [u0, 0.0])]
    };
    let col = |k: f32| [side[0] * k + 0.02, side[1] * k + 0.02, side[2] * k + 0.02];
    // four slanted strips round a face: they catch the light along the edges as moulded plastic does
    let rim = |z: f32, s: f32| -> Vec<Vertex> {
        let (x0, y0, x1, y1) = (hw - e, hh - e, hw, hh);
        let zi = z; let zo = z - s * e;
        let mut o = Vec::new();
        o.extend(flat_quad([-0.7, 0.0, 0.7 * s], [-x1, -y1, zo], [-x0, -y0, zi], [-x0, y0, zi], [-x1, y1, zo], col(1.15)));
        o.extend(flat_quad([0.7, 0.0, 0.7 * s], [x0, -y0, zi], [x1, -y1, zo], [x1, y1, zo], [x0, y0, zi], col(0.95)));
        o.extend(flat_quad([0.0, 0.7, 0.7 * s], [-x0, y0, zi], [x0, y0, zi], [x1, y1, zo], [-x1, y1, zo], col(1.25)));
        o.extend(flat_quad([0.0, -0.7, 0.7 * s], [-x1, -y1, zo], [x1, -y1, zo], [x0, -y0, zi], [-x0, -y0, zi], col(0.6)));
        o
    };
    let (x, y) = (hw - e, hh - e);
    let mut front = tex([0.0, 0.0, 1.0], [-x, -y, hd], [x, -y, hd], [x, y, hd], [-x, y, hd], 0.0, 1.0);
    front.extend(rim(hd, 1.0));
    let mut back = tex([0.0, 0.0, -1.0], [x, -y, -hd], [-x, -y, -hd], [-x, y, -hd], [x, y, -hd], 0.0, spine);
    back.extend(rim(-hd, -1.0));
    let z = hd - e;
    let mut sides = Vec::new();
    let mut print = Vec::new();
    if spine < 0.999 { print = tex([-1.0, 0.0, 0.0], [-hw, -hh, -z], [-hw, -hh, z], [-hw, hh, z], [-hw, hh, -z], spine + 0.004, 1.0); }
    else { sides.extend(flat_quad([-1.0, 0.0, 0.0], [-hw, -hh, -z], [-hw, -hh, z], [-hw, hh, z], [-hw, hh, -z], col(0.95))); }
    // the opening side: two halves with the gap between them
    let g = 0.004;
    sides.extend(flat_quad([1.0, 0.0, 0.0], [hw, -hh, z], [hw, -hh, g], [hw, hh, g], [hw, hh, z], col(0.75)));
    sides.extend(flat_quad([1.0, 0.0, 0.0], [hw, -hh, g], [hw, -hh, -g], [hw, hh, -g], [hw, hh, g], [0.008, 0.008, 0.01]));
    sides.extend(flat_quad([1.0, 0.0, 0.0], [hw, -hh, -g], [hw, -hh, -z], [hw, hh, -z], [hw, hh, -g], col(0.7)));
    sides.extend(flat_quad([0.0, 1.0, 0.0], [-hw, hh, z], [hw, hh, z], [hw, hh, -z], [-hw, hh, -z], col(0.85)));
    sides.extend(flat_quad([0.0, -1.0, 0.0], [-hw, -hh, -z], [hw, -hh, -z], [hw, -hh, z], [-hw, -hh, z], col(0.5)));
    [front, back, sides, print]
}

fn stuff(mut v: Vec<Vertex>, kind: f32) -> Vec<Vertex> { for x in v.iter_mut() { x.tint[3] = kind; } v }

/// The solid parts of the shelf the boxes stand on: its board, the uprights and the board above with its lamp strip.
fn furniture(r: Room, floor: f32, aspect: f32) -> Vec<Vertex> {
    let mut o = Vec::new();
    if r.shelf == 0 { return o; }
    let wide = (aspect * 3.4).max(1.5); // past the edges of the screen
    let (front, back, high) = (0.62f32, -1.75f32, 1.02f32);
    let (kind, col) = match r.shelf { 1 => (2.0, [0.34, 0.17, 0.075]), 2 => (3.0, [0.42, 0.45, 0.50]), 3 => (3.0, [0.028, 0.031, 0.038]), _ => (5.0, [0.045, 0.048, 0.058]) };
    let glow = |v: Vec<Vertex>, k: f32| -> Vec<Vertex> { let mut v = v; for x in v.iter_mut() { x.tint = [r.accent[0] * k, r.accent[1] * k, r.accent[2] * k, 4.0]; } v };
    let warm = r.light == 3;
    if r.shelf != 2 {
        // the top of the board is left to panes(): it lets the mirrored boxes through a little
        o.extend(stuff(flat_quad([0.0, 0.0, 1.0], [-wide, floor - 0.10, front], [wide, floor - 0.10, front], [wide, floor, front], [-wide, floor, front], col), kind));
        o.extend(stuff(flat_quad([0.0, -1.0, 0.0], [-wide, floor - 0.10, back], [wide, floor - 0.10, back], [wide, floor - 0.10, front], [-wide, floor - 0.10, front], [col[0] * 0.4, col[1] * 0.4, col[2] * 0.4]), kind));
        o.extend(stuff(cuboid([-wide, high, back], [wide, high + 0.09, front - 0.25], col), kind));
        // the back panel in planks
        let n = 9; for i in 0..n { let (a, b) = (-wide + 2.0 * wide * i as f32 / n as f32, -wide + 2.0 * wide * (i + 1) as f32 / n as f32); let k = 0.42 + 0.08 * ((i * 7 % 5) as f32 / 4.0);
            o.extend(stuff(flat_quad([0.0, 0.0, 1.0], [a + 0.006, floor, back], [b - 0.006, floor, back], [b - 0.006, high, back], [a + 0.006, high, back], [col[0] * k, col[1] * k, col[2] * k]), kind)); }
        o.extend(flat_quad([0.0, 0.0, 1.0], [-wide, floor, back - 0.004], [wide, floor, back - 0.004], [wide, high, back - 0.004], [-wide, high, back - 0.004], [0.003, 0.003, 0.004]));
    }
    // the light strips: under the board above, and along the front edge
    let lamp = |y: f32, z: f32, h: f32| flat_quad([0.0, 0.0, 1.0], [-wide, y, z], [wide, y, z], [wide, y + h, z], [-wide, y + h, z], [0.0; 3]);
    let set = |v: Vec<Vertex>| if warm { let mut v = v; for x in v.iter_mut() { x.tint = [1.6, 1.0, 0.5, 4.0]; } v } else { glow(v, 1.7) };
    if r.shelf != 2 { o.extend(set(lamp(high - 0.014, front - 0.249, 0.014))); }
    o.extend(set(lamp(floor - 0.062, front + 0.002, if r.shelf == 1 { 0.008 } else { 0.014 })));
    o
}

/// What light passes through: the top of the board (so the boxes mirror in it) and, on the glass shelf, the whole plate.
fn panes(r: Room, floor: f32, aspect: f32) -> Vec<Vertex> {
    let mut o = Vec::new();
    if r.shelf == 0 { return o; }
    let wide = (aspect * 3.4).max(1.5);
    let (front, back) = (0.62f32, -1.75f32);
    let top = |c: [f32; 3], a: f32| stuff(flat_quad([0.0, 1.0, 0.0], [-wide, floor, front], [wide, floor, front], [wide, floor, back], [-wide, floor, back], c), a);
    match r.shelf {
        1 => o.extend(top([0.30, 0.15, 0.065], 0.80)),
        3 => o.extend(top([0.028, 0.031, 0.038], 0.50)),
        4 => o.extend(top([0.032, 0.035, 0.045], 0.45)),
        _ => { // the plate: its top, and its green-blue edge that gathers the light
            o.extend(top([0.30, 0.46, 0.50], 0.10));
            let edge = [0.25 + r.accent[0] * 0.5, 0.55 + r.accent[1] * 0.4, 0.62 + r.accent[2] * 0.35];
            o.extend(stuff(flat_quad([0.0, 0.0, 1.0], [-wide, floor - 0.075, front], [wide, floor - 0.075, front], [wide, floor, front], [-wide, floor, front], edge), 0.62));
        }
    }
    o
}

const HW: f32 = 0.5;
const HH: f32 = 0.7;
const HD: f32 = 0.06;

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

/// The mirrored side of the disc: its own place on the disc goes along, the shader draws the rainbow with it.
fn disc(mut v: Vec<Vertex>) -> Vec<Vertex> { for x in v.iter_mut() { x.uv = [x.pos[0], x.pos[1]]; x.tint[3] = 8.0; } v }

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

/// From here on the disc is wholly inside the console.
const IN_SLOT: f32 = 0.74;
/// Where the middle of the console stands, and its half width, half height of the black middle, and depth.
const CON: Vec3 = Vec3::new(0.0, -0.62, 1.55);
const CW: f32 = 0.60;
const CD: f32 = 0.40;
const SLOT: f32 = 0.010;

fn ease(k: f32) -> f32 { let k = k.clamp(0.0, 1.0); k * k * (3.0 - 2.0 * k) }

/// One of the two white shells: a sheet that bends up towards its ends and rolls over at the front, with its edge. [s] 1 the upper one, -1 the lower.
fn shell(s: f32, lite: bool) -> Vec<Vertex> {
    let (nx, nz) = if lite { (14, 4) } else { (32, 8) };
    let white = [0.60f32, 0.61, 0.635];
    let at = |i: usize, j: usize| -> Vec3 {
        let u = i as f32 / nx as f32 * 2.0 - 1.0; let t = j as f32 / nz as f32;
        let a = u.abs();
        // the front edge sweeps forward in the middle and back at the ends, the ends rise like wings
        let front = CD + 0.060 - 0.045 * a.powi(4);
        let z = -CD - 0.02 + (front + CD + 0.02) * t;
        let y = 0.088 + 0.060 * a.powf(2.6) + 0.016 * (1.0 - a * a) - 0.026 * t.powi(6);
        Vec3::new(u * (CW + 0.05 - 0.03 * (1.0 - t)), s * y, z)
    };
    let nrm = |i: usize, j: usize| -> Vec3 {
        let dx = at((i + 1).min(nx), j) - at(i.saturating_sub(1), j); let dz = at(i, (j + 1).min(nz)) - at(i, j.saturating_sub(1));
        let n = dz.cross(dx).normalize_or_zero(); if n.y * s < 0.0 { -n } else { n }
    };
    let v = |p: Vec3, n: Vec3, k: f32| Vertex { pos: p.to_array(), normal: n.to_array(), uv: [0.5, 0.5], tint: [white[0] * k, white[1] * k, white[2] * k, 0.0] };
    let thick = Vec3::new(0.0, -s * 0.022, 0.0);
    let mut o = Vec::new();
    for i in 0..nx { for j in 0..nz {
        let q = [(i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1)];
        for k in [0, 1, 2, 0, 2, 3] { let (a, b) = q[k]; let e = (a as f32 / nx as f32 * 2.0 - 1.0).abs(); o.push(v(at(a, b), nrm(a, b), (0.62 + 0.38 * b as f32 / nz as f32) * (1.0 - 0.25 * e.powi(6)))); }
        // seen from the slot's side it is dark
        for k in [0, 1, 2, 0, 2, 3] { let (a, b) = q[k]; o.push(v(at(a, b) + thick, -nrm(a, b), 0.16)); }
    } }
    // its rim, rounded towards the viewer
    for i in 0..nx { let (a, b) = (at(i, nz), at(i + 1, nz)); let n = Vec3::new(0.0, s * 0.35, 1.0).normalize(); for p in [a, b, b + thick, a, b + thick, a + thick] { o.push(v(p, n, 0.92)); } }
    for e in [0usize, nx] { let n = Vec3::new(if e == 0 { -1.0 } else { 1.0 }, 0.0, 0.2).normalize(); for j in 0..nz { let (a, b) = (at(e, j), at(e, j + 1)); for p in [a, b, b + thick, a, b + thick, a + thick] { o.push(v(p, n, 0.80)); } } }
    o
}

/// The console: a glossy black middle between two white shells, vents along its sides, a disc slot with a metal lip, two sockets, two small keys and a line of blue light under each shell.
/// [power] 0 asleep, up to 1 awake (the light runs out from the middle); [read] the drive at work.
fn console(power: f32, read: f32, time: f32, lite: bool) -> Vec<Vertex> {
    let mut o = Vec::new();
    let black = [0.007, 0.0075, 0.010];
    let f = CD; // the front of the black middle
    o.extend(cuboid([-CW + 0.02, -0.075, -CD], [CW - 0.02, 0.075, f], black));
    // vents: fine fins at both ends of the front
    let fins = if lite { 5 } else { 11 };
    for side in [-1.0f32, 1.0] { for k in 0..fins { let x = side * (0.425 + 0.13 * k as f32 / fins as f32); o.extend(flat_quad([0.35 * side, 0.0, 0.94], [x - 0.003, -0.044, f + 0.003], [x + 0.003, -0.044, f + 0.003], [x + 0.003, 0.044, f + 0.003], [x - 0.003, 0.044, f + 0.003], [0.060, 0.062, 0.070])); } }
    // the slot: a dark mouth in a brushed frame
    let bar = |x0: f32, y0: f32, x1: f32, y1: f32, z: f32, c: [f32; 3], k: f32| stuff(flat_quad([0.0, 0.0, 1.0], [x0, y0, z], [x1, y0, z], [x1, y1, z], [x0, y1, z], c), k);
    o.extend(bar(-0.385, SLOT - 0.017, 0.385, SLOT + 0.017, f + 0.002, [0.16, 0.165, 0.18], 3.0));
    o.extend(bar(-0.375, SLOT - 0.008, 0.375, SLOT + 0.008, f + 0.004, [0.0, 0.0, 0.0], 4.0));
    // sockets and keys
    o.extend(bar(-0.36, -0.042, -0.30, -0.026, f + 0.003, [0.09, 0.093, 0.10], 3.0)); o.extend(bar(-0.353, -0.038, -0.307, -0.030, f + 0.005, [0.0, 0.0, 0.0], 4.0));
    o.extend(bar(-0.27, -0.040, -0.235, -0.028, f + 0.003, [0.09, 0.093, 0.10], 3.0)); o.extend(bar(-0.264, -0.037, -0.241, -0.031, f + 0.005, [0.0, 0.0, 0.0], 4.0));
    let key = 0.10 + 0.9 * power;
    o.extend(bar(0.24, -0.038, 0.285, -0.031, f + 0.004, [0.30, 0.31, 0.33], 3.0));
    o.extend(bar(0.315, -0.038, 0.36, -0.031, f + 0.004, [0.12 * key, 0.45 * key, 1.15 * key], 4.0));
    // the light: a line under each shell, out from the middle as it wakes, breathing while the disc is read
    let n = if lite { 16 } else { 36 };
    for i in 0..n {
        let (a, b) = (i as f32 / n as f32 * 2.0 - 1.0, (i + 1) as f32 / n as f32 * 2.0 - 1.0); let m = ((a + b) * 0.5).abs();
        let on = ((power * 1.35 - m) / 0.30).clamp(0.0, 1.0); let run = read * 0.7 * (0.5 + 0.5 * (m * 9.0 - time * 7.0).sin());
        let k = 0.05 + on * (1.0 + run); let c = [0.10 * k, 0.42 * k, 1.30 * k];
        let edge = |u: f32| (u * (CW - 0.02), 0.031 + 0.060 * u.abs().powf(2.6) + 0.016 * (1.0 - u * u), CD + 0.048 - 0.045 * u.abs().powi(4));
        let (p, q) = (edge(a), edge(b));
        for s in [1.0f32, -1.0] { let h = 0.007;
            o.extend(stuff(flat_quad([0.0, 0.0, 1.0], [p.0, s * p.1 - h, p.2], [q.0, s * q.1 - h, q.2], [q.0, s * q.1 + h, q.2], [p.0, s * p.1 + h, p.2], c), 4.0)); }
    }
    o.extend(shell(1.0, lite)); o.extend(shell(-1.0, lite));
    // the feet
    for x in [-0.42f32, 0.42] { o.extend(cuboid([x - 0.06, -0.125, -0.2], [x + 0.06, -0.09, 0.2], [0.02, 0.02, 0.022])); }
    o
}

type Piece = (Mat4, Vec<Vertex>, Option<usize>);
/// A disc: its print (the cover of game [art]) with the clear ring in the middle, and the mirror underneath.
fn whole_disc(out: &mut Vec<Piece>, dm: Mat4, art: usize) {
    let mut label = ring(0.115, 0.405, 0.0, [1.0, 1.0, 1.0]);
    for v in label.iter_mut() { v.uv = [0.5 + v.pos[0] / 0.86, 0.42 - v.pos[1] / 0.86 * 0.70]; v.tint = [1.0, 1.0, 1.0, 1.0]; }
    out.push((dm, label, Some(art)));
    out.push((dm, disc(ring(0.405, 0.42, 0.0, [0.70, 0.72, 0.77])), None));
    out.push((dm, disc(ring(0.055, 0.115, 0.0, [0.62, 0.64, 0.70])), None));
    out.push((dm * Mat4::from_rotation_y(std::f32::consts::PI), disc(ring(0.055, 0.42, 0.004, [0.65, 0.67, 0.72])), None));
}

/// What is seen once the chosen box opens: the inside of the case and of the lid, the disc, and the console it goes into.
/// Each mesh comes with its own matrix (box space for the case, world space for the moving disc and the console).
fn case_extras(m: Mat4, open: f32, insert: f32, sel: usize, inside: Option<usize>, eject: f32, time: f32, lite: bool, aspect: f32) -> Vec<Piece> {
    let mut out: Vec<Piece> = Vec::new();
    let tray = [0.025, 0.025, 0.03];
    // the tray inside the case, just behind where the lid was
    out.push((m, flat_quad([0.0, 0.0, 1.0], [-HW + 0.02, -HH + 0.02, HD - 0.012], [HW - 0.02, -HH + 0.02, HD - 0.012], [HW - 0.02, HH - 0.02, HD - 0.012], [-HW + 0.02, HH - 0.02, HD - 0.012], tray), None));
    // the bed the disc lies in, and the hub that holds it
    out.push((m, ring(0.425, 0.44, HD - 0.010, [0.075, 0.075, 0.085]), None));
    out.push((m, ring(0.0, 0.052, HD - 0.002, [0.22, 0.22, 0.25]), None));
    // the inside of the lid (a plain sleeve, not the cover printed backwards)
    let li = m * lid_hinge(open);
    out.push((li, flat_quad([0.0, 0.0, -1.0], [HW - 0.02, -HH + 0.02, HD - 0.004], [-HW + 0.02, -HH + 0.02, HD - 0.004], [-HW + 0.02, HH - 0.02, HD - 0.004], [HW - 0.02, HH - 0.02, HD - 0.004], [0.86, 0.86, 0.9]), None));

    // the console rises out of the floor under the box
    let c = ease(open * 1.4);
    let fit = (aspect * 1.84).clamp(0.55, 1.25); // as wide as the screen lets it be
    let at = CON + Vec3::new(0.0, -(1.0 - c) * 0.5, 0.0);
    let read = ((insert - IN_SLOT) / 0.08).clamp(0.0, 1.0);
    let power = (0.22 * c + ((insert - 0.40) / 0.45).clamp(0.0, 1.0)).max(if inside.is_some() { 0.5 * (1.0 - eject) } else { 0.0 }).min(1.0);
    out.push((Mat4::from_translation(at) * Mat4::from_scale(Vec3::new(fit, fit * c.max(0.01), fit)), console(power, read, time, lite), None));

    let flat = Quat::from_rotation_x(-std::f32::consts::FRAC_PI_2 + 0.0);
    let size = 0.86 * fit;
    let mouth = at + Vec3::new(0.0, SLOT, CD) * fit;
    // lying in front of the slot, then drawn in: the front of the console hides what has gone in
    let ready = mouth + Vec3::new(0.0, 0.0, 0.42 * size + 0.06);
    let gone = mouth - Vec3::new(0.0, 0.0, 0.42 * size + 0.012);

    // the disc that was in there comes out, up and away before the new one goes in
    if let Some(j) = inside { if eject > 0.0 {
        let a = ease(eject / 0.5); let b = ease((eject - 0.5) / 0.5);
        let pos = gone.lerp(ready, a) + Vec3::new(-1.9 * b, 0.75 * b, 0.35 * b);
        let q = Quat::from_rotation_z(0.6 * b) * Quat::from_rotation_x(0.9 * b) * flat * Quat::from_rotation_z(eject * 4.0);
        whole_disc(&mut out, Mat4::from_scale_rotation_translation(Vec3::splat(size), q, pos), j);
    } }

    // this game's disc: on its hub, off it, through the air in an arc and lying down, then into the slot
    let home = m * Mat4::from_translation(Vec3::new(0.0, 0.0, HD - 0.006));
    if insert < IN_SLOT && inside != Some(sel) {
        let (hs, hq, hp) = home.to_scale_rotation_translation();
        let fly = ease(insert / 0.42); let slide = ease((insert - 0.46) / (IN_SLOT - 0.46));
        let lift = hq * Vec3::Z * (0.30 * (fly * std::f32::consts::PI).sin());
        let pos = hp.lerp(ready, fly) + lift + Vec3::new(0.0, 0.16 * (fly * std::f32::consts::PI).sin(), 0.0);
        let q = hq.slerp(flat, ease(fly)) * Quat::from_rotation_z(fly * 5.2 + slide * 1.4);
        whole_disc(&mut out, Mat4::from_scale_rotation_translation(Vec3::splat(hs.x + (size - hs.x) * fly), q, pos.lerp(gone, slide)), sel);
    }
    out
}
