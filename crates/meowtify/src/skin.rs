//! First-launch and Settings theme/layout picker (Spotify, TIDAL, Apple Music, Liquid Glass).
use super::*;

/// Miniature window preview for each built-in layout.
fn preview(ui: &mut Ui, a: Rect, skin: Skin) {
    let k = a.width() / 100.;
    let at = |x: f32, y: f32, w: f32, h: f32| sub(a, x * k, y * k, w * k, h * k);
    let line = Color::white(0.32);
    let mut p = ui.painter();
    match skin {
        Skin::Spotify => {
            let panel = Color::hex(0x121212);
            p.fill(a, 6., Color::hex(0));
            p.fill(at(40., 2.5, 26., 4.), Corner::Capsule, Color::hex(0x2a2a2a));
            p.fill(at(34., 2.5, 4., 4.), Corner::Capsule, Color::hex(0x2a2a2a));
            p.fill(at(2., 9., 20., 40.), 3., panel);
            p.fill(at(24., 9., 74., 40.), 3., panel);
            p.gradient(at(24., 9., 74., 22.), 3., Color::hex(0x3f6db5), panel, vec2(0., 1.));
            p.fill(at(28., 13., 13., 13.), 2., Color::hex(0x8fb4e8));
            p.fill(at(44., 19., 30., 5.), 2., Color::WHITE);
            p.fill(at(28., 29., 5., 5.), Corner::Capsule, Color::hex(0x1ed760));
            for n in 0..3 {
                p.fill(at(28., 37. + n as f32 * 4., 40., 1.4), 1., line);
            }
            for n in 0..5 {
                p.fill(at(4., 12. + n as f32 * 7., 5., 5.), 1.5, Color::hex(0x3a3a3a));
                p.fill(at(11., 13.8 + n as f32 * 7., 8., 1.4), 1., line);
            }
            p.fill(at(36., 55.5, 28., 1.), 1., line);
            p.fill(at(48., 50.7, 3.6, 3.6), Corner::Capsule, Color::WHITE);
            p.fill(at(3., 51., 6., 6.), 1.5, Color::hex(0x8fb4e8));
        }
        Skin::Tidal => {
            // Pure-black TIDAL desktop preview with sharp corners, hairline sidebar & white play button
            p.fill(a, 6., Color::hex(0x000000));
            p.fill(at(0., 0., 22., 59.), 0., Color::hex(0x080809));
            p.fill(at(22., 0., 0.5, 59.), 0., Color::white(0.10));
            // 3 tiny diamond dots for TIDAL logo vibe
            p.fill(at(4., 4., 2.2, 2.2), 0.4, Color::WHITE);
            p.fill(at(6.8, 4., 2.2, 2.2), 0.4, Color::WHITE);
            p.fill(at(9.6, 4., 2.2, 2.2), 0.4, Color::WHITE);
            p.fill(at(5.4, 6.6, 2.2, 2.2), 0.4, Color::WHITE);
            // Active sidebar pill
            p.fill(at(2.5, 11., 17., 5.2), 1.6, Color::hex(0x1f1f22));
            p.fill(at(4.5, 12.8, 10., 1.5), 1., Color::WHITE);
            for n in 0..5 {
                p.fill(at(4., 20. + n as f32 * 6.5, 4., 4.), 0.8, Color::hex(0x28282c));
                p.fill(at(10., 21.3 + n as f32 * 6.5, 9., 1.3), 1., Color::white(0.28));
            }
            // Top search pill
            p.fill(at(70., 3.2, 24., 4.6), Corner::Capsule, Color::hex(0x1c1c1f));
            // Blurred halo behind centered album art
            p.gradient(at(23., 9., 76., 22.), 0., Color::hex(0x2f2a22), Color::hex(0x000000), vec2(0., 1.));
            p.fill(at(51., 10.5, 18., 18.), 1.2, Color::hex(0xd6c79c));
            p.fill(at(27., 21., 18., 3.6), 1., Color::WHITE);
            // Crisp white circular play button + outline icons
            p.fill(at(27., 27., 5.4, 5.4), Corner::Capsule, Color::WHITE);
            p.fill(at(34.5, 27., 5.4, 5.4), Corner::Capsule, Color::hex(0x1d1d20));
            // Underline tab + hairline divider
            p.fill(at(27., 35.5, 7., 0.9), 0., Color::WHITE);
            p.fill(at(27., 36.4, 68., 0.5), 0., Color::white(0.12));
            // Album row (sharp square covers)
            for n in 0..4 {
                let x = 27. + n as f32 * 17.5;
                p.fill(at(x, 40., 14.5, 14.5), 1., Color::hex(0x26262a + n * 0x0b0709));
            }
        }
        Skin::AppleMusic => {
            // Apple Music desktop preview: matte #1f1f1f canvas, #232325 sidebar, white music logo, #58c3ee icons & bottom pill
            p.fill(a, 6., Color::hex(0x1f1f1f));
            p.fill(at(0., 0., 23., 59.), 0., Color::hex(0x232325));
            p.fill(at(23., 0., 0.5, 59.), 0., Color::white(0.08));
            p.fill(at(4.0, 4.3, 3.0, 3.4), 0.7, Color::WHITE);
            p.fill(at(8.2, 5.2, 9.5, 1.9), 1., Color::WHITE);
            p.fill(at(2.8, 12.2, 17.4, 4.6), 1.4, Color::white(0.11));
            p.fill(at(4.5, 13.7, 2.0, 2.0), 0.5, Color::hex(0x58c3ee));
            p.fill(at(8., 14.0, 9., 1.4), 1., Color::WHITE);
            for n in 0..5 {
                p.fill(at(4.5, 20.5 + n as f32 * 5.6, 1.9, 1.9), 0.5, Color::hex(0x58c3ee));
                p.fill(at(8., 20.8 + n as f32 * 5.6, 10.5, 1.2), 1., line);
            }
            // Bold "Home" header + tall portrait Top Picks cards with generous left gap
            p.fill(at(28., 6., 15., 3.8), 1., Color::WHITE);
            for n in 0..4 {
                let x = 28. + n as f32 * 17.0;
                p.fill(at(x, 12.5, 14.6, 21.5), 2.2, Color::hex(0xd45b42 + n * 0x112a33));
            }
            // Clean square album shelf below
            for n in 0..4 {
                let x = 28. + n as f32 * 17.0;
                p.fill(at(x, 38., 14.4, 14.4), 1.8, Color::hex(0x3a3a3f + n * 0x0b0b0d));
            }
            // Floating bottom dark playback capsule
            p.fill(at(36., 47., 50., 9.5), Corner::Capsule, Color::hex(0x252528));
            p.stroke(at(36., 47., 50., 9.5), Corner::Capsule, 0.7, Color::white(0.16));
            p.fill(at(53., 49., 5.0, 5.0), 1., Color::hex(0xe4c7a4));
            p.fill(at(60., 50.2, 12., 1.5), 1., Color::WHITE);
            p.fill(at(53., 54.8, 11., 0.8), 0., Color::WHITE);
        }
        Skin::Glass => {
            let glass = Color::white(0.15);
            p.gradient(a, 6., Color::hex(0x6d55b8), Color::hex(0x1b1a3a), vec2(0.4, 1.));
            p.fill(at(3., 4., 22., 51.), 5., glass);
            p.fill(at(30., 7., 13., 13.), 3., Color::hex(0xe7beff));
            p.fill(at(46., 9., 28., 4.), 2., Color::WHITE);
            for n in 0..5 {
                p.fill(at(30., 24. + n as f32 * 4.4, 50., 1.4), 1., line);
                p.fill(at(6., 9. + n as f32 * 8., 5., 5.), 1.5, Color::white(0.24));
                p.fill(at(13., 10.8 + n as f32 * 8., 9., 1.4), 1., line);
            }
            p.fill(at(34., 45., 58., 9.), Corner::Capsule, Color::white(0.24));
            p.fill(at(36., 46.5, 6., 6.), 2., Color::hex(0xe7beff));
            p.fill(at(60., 46.8, 5.4, 5.4), Corner::Capsule, Color::WHITE);
        }
    }
}

/// Small windows of a few of the shipped themes.
fn themes_preview(ui: &mut Ui, a: Rect) {
    let (w, h) = ((a.width() - 6.) * 0.5, (a.height() - 6.) * 0.5);
    for (n, theme) in themes::shipped().iter().take(4).enumerate() {
        let b = sub(a, (n % 2) as f32 * (w + 6.), (n / 2) as f32 * (h + 6.), w, h);
        themes::preview_file(ui, b, theme);
    }
}

/// What can be chosen as the look of the app.
#[derive(Clone, Copy, PartialEq)]
pub enum Choice {
    Layout(Skin),
    Themes,
}
impl Choice {
    pub const LAYOUTS: [Self; 4] = [
        Self::Layout(Skin::Spotify),
        Self::Layout(Skin::Tidal),
        Self::Layout(Skin::AppleMusic),
        Self::Layout(Skin::Glass),
    ];
    pub const ALL: [Self; 5] = [
        Self::LAYOUTS[0],
        Self::LAYOUTS[1],
        Self::LAYOUTS[2],
        Self::LAYOUTS[3],
        Self::Themes,
    ];
}

fn grid_cols(n: usize) -> usize {
    match n {
        4 => 2,
        5 => 3,
        _ => n.max(1),
    }
}

/// Total height for [`cards`] laid out cleanly for `n` items in width `w`.
pub fn cards_height(w: f32, n: usize) -> f32 {
    let cols = grid_cols(n);
    let rows = (n + cols - 1) / cols;
    let cw = (w - 16. * (cols - 1) as f32) / cols as f32;
    let pic_h = (cw - 24.) * 0.50;
    let ch = pic_h + 84.;
    rows as f32 * ch + (rows.saturating_sub(1)) as f32 * 14.
}

/// Theme/layout card grid. Returns the choice pressed.
pub fn cards(ui: &mut Ui, a: Rect, choices: &[Choice], on: Option<Choice>) -> Option<Choice> {
    let cols = grid_cols(choices.len());
    let rows = (choices.len() + cols - 1) / cols;
    let gap_x = 16.;
    let gap_y = 14.;
    let w = (a.width() - gap_x * (cols - 1) as f32) / cols as f32;
    let h = (a.height() - gap_y * (rows.saturating_sub(1)) as f32) / rows as f32;
    let mut picked = None;
    for (n, &choice) in choices.iter().enumerate() {
        let name = match choice {
            Choice::Layout(skin) => Skin::ALL.iter().find(|s| s.0 == skin).map_or("", |s| s.1),
            Choice::Themes => tr("Themes"),
        };
        let col = n % cols;
        let row = n / cols;
        let b = sub(a, col as f32 * (w + gap_x), row as f32 * (h + gap_y), w, h);
        let (r, hv) = hit(ui, ("skin", n), b, name);
        let t = ui.ctx.animate_bool(r.id.with("on"), on == Some(choice), Tuning::SNAP);
        ui.painter().fill(b, 12., Color::white(0.06 + 0.05 * hv));
        ui.painter().stroke(b, 12., 2., accent_color().fade(t.max(hv * 0.5)));
        let pic = sub(b, 12., 12., w - 24., (w - 24.) * 0.50);
        let what = match choice {
            Choice::Layout(skin) => {
                preview(ui, pic, skin);
                match skin {
                    Skin::Spotify => tr("Classic flat dark layout. Lightest on the GPU."),
                    Skin::Tidal => tr("Pure black, crisp white controls, sharp covers."),
                    Skin::AppleMusic => tr("Flat matte dark layout with floating capsule player."),
                    Skin::Glass => tr("Blurred glass over the artwork."),
                }
            }
            Choice::Themes => {
                themes_preview(ui, pic);
                tr("Ready-made looks, and those you make.")
            }
        };
        match choice {
            Choice::Layout(skin) => {
                ui_variants::brand_mark(ui, sub(b, 14., pic.height() + 22., 20., 20.), skin);
                text(ui, sub(b, 40., pic.height() + 20., w - 54., 24.), name, 16., Weight::Bold, WHITE);
            }
            Choice::Themes => {
                text(ui, sub(b, 14., pic.height() + 20., w - 28., 24.), name, 16., Weight::Bold, WHITE);
            }
        }
        let l = clamp(ui, what, 12.5, Weight::Regular, w - 28., 2);
        ui.painter().text(vec2(b.left() + 14., pic.bottom() + 34.), &l, muted_color());
        if r.clicked() {
            picked = Some(choice)
        }
    }
    picked
}

/// First-run 2x2 picker showing Spotify, TIDAL, Apple Music, and Liquid Glass.
pub fn choose(ctx: &mut Context) -> Option<Skin> {
    let s = ctx.screen;
    let w = (s.width() - 64.).min(760.);
    let h = cards_height(w, Choice::LAYOUTS.len()).min((s.height() - 160.).max(320.));
    let area = Rect::from_center_size(s.center(), vec2(w, h + 102.));
    region(ctx, "choose-skin", area, |ui| {
        center(ui, sub(area, 0., 0., w, 44.), tr("How should Meowtify look?"), 32., Weight::Bold, WHITE);
        center(ui, sub(area, 0., 48., w, 24.), tr("You can switch at any time in Settings."), 15., Weight::Regular, MUTED);
        cards(ui, sub(area, 0., 102., w, h), &Choice::LAYOUTS, None)
    })
    .and_then(|choice| match choice {
        Choice::Layout(skin) => Some(skin),
        Choice::Themes => None,
    })
}

/// Stores the initial skin before sign-in. Afterwards [`Desk::save`] persists it.
pub fn store(skin: Skin) {
    store_value("skin", serde_json::json!(skin));
}

pub fn store_value(key: &str, value: serde_json::Value) {
    if cfg!(test) { return; }
    let dir = user_data::data_dir();
    let path = dir.join("interface.json");
    let old = std::fs::read(&path).ok();
    let mut all = old.as_ref().and_then(|b| serde_json::from_slice::<serde_json::Map<_, _>>(b).ok()).unwrap_or_else(|| {
        if old.is_some() {
            let _ = std::fs::copy(&path, path.with_extension("json.bak"));
        }
        Default::default()
    });
    if !all.contains_key("zoom") && !all.contains_key("zoom_percent") {
        all.insert("zoom_percent".into(), serde_json::json!(DEFAULT_ZOOM));
    }
    all.insert(key.into(), value);
    let _ = std::fs::create_dir_all(&dir);
    let _ = std::fs::write(path, serde_json::Value::Object(all).to_string());
}

impl Desk {
    pub fn set_skin(&mut self, ctx: &mut Context, skin: Skin) {
        if css::spotify() && !matches!(skin, Skin::Spotify | Skin::Tidal) && self.editing_mix() {
            self.request_mix_action(mixer::MixAction::ChangeSkin(skin), ctx);
            return;
        }
        // Preset gallery themes are Spotify-only; clear them when switching to any other layout.
        if skin != Skin::Spotify {
            self.v.gallery = false;
            if self.whole_theme() {
                self.extra.theme.clear();
            }
        }
        self.extra.skin = Some(skin);
        css::set_skin(skin);
        self.look = Look::of(skin).themed(&css::active());
        self.look.apply(ctx);
        self.art.clear(ctx);
        ctx.close_popups();
        self.v.lyrics_open = false;
        if self.v.pane == Pane::Lyrics {
            self.v.pane = Pane::None
        }
        self.save();
        ctx.request_repaint()
    }
}

#[test]
fn a_choice_before_signing_in_keeps_the_other_settings() {
    let before = serde_json::json!({ "skin": Skin::Spotify, "zoom": 1 });
    let extra: Extras = serde_json::from_value(before).unwrap();
    assert_eq!((extra.skin, extra.zoom, extra.lyric_size), (Some(Skin::Spotify), 1, 1));
    assert_eq!(serde_json::from_str::<Extras>("{}").unwrap().skin, None, "older settings ask once");
}
