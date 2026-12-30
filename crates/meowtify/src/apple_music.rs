//! Apple Music desktop layout: frosted translucent left sidebar, top transport bar with
//! centered glass playback capsule, and pure black (or optional artwork-tinted) backdrop.
use super::*;
use menus::Menu;
use rust_glass::geometry::lerp;
use shell::{PAGE_MIN, RAIL, SLIDE};

const TOP_H: f32 = 54.;
const SIDE_W: f32 = 248.;
const HAIRLINE: f32 = 0.08;

impl Desk {
    pub(crate) fn apple_music_layout(&mut self, ctx: &mut Context) {
        let s = ctx.screen;
        self.v.library_typing = false;
        self.v.playlist_find_typing = false;
        let strip = if self.v.fullscreen { 0. } else { chrome::top_inset(30.) };
        let song = self.audio.now_playing.clone();
        let pane_mode = !matches!(self.v.pane, Pane::None | Pane::Lyrics);
        let lyrics_mode = self.v.lyrics_open || self.v.pane == Pane::Lyrics;
        if pane_mode {
            self.v.last_pane = self.v.pane;
        }
        let inspector_room = (s.width() - RAIL - PAGE_MIN - 24.).max(shell::INSPECTOR_MIN);
        let can_resize_side = pane_mode && !self.v.fullscreen && inspector_room > shell::INSPECTOR_MIN + 1.;
        let inspector_r = can_resize_side.then(|| self.pull_inspector(ctx, sidebar::WIDTH, inspector_room));
        let side_w = self.inspector_width(sidebar::WIDTH, inspector_room);
        let slide = |ctx: &mut Context, name: &str, on: bool| ctx.animate_bool(Id::new(name), on, SLIDE).clamp(0., 1.);
        let fold = slide(ctx, "library-fold", self.v.rail);
        let pane = slide(ctx, "inspector", pane_mode);
        let expand = slide(ctx, "expand", self.v.expanded);

        let shelf_w = lerp(SIDE_W, RAIL, fold);
        let shelf = rect(0., strip, shelf_w, s.bottom() - strip);
        let side = rect(s.right() - side_w * pane, strip + TOP_H, side_w, (s.bottom() - strip - TOP_H).max(0.));
        let covers = s.width() - shelf_w - side_w < PAGE_MIN;
        let main_right = if covers { s.right() } else { side.left() };
        let main = Rect { min: vec2(shelf.right() + 1., strip + TOP_H), max: vec2(main_right, s.bottom()) };
        let list_find = self.v.playlist_find_open && self.can_find() && expand < 0.5 && !lyrics_mode;
        let list_find_w = (main.width() - 48.).clamp(240., 420.);
        let list_find_rect = rect(main.right() - list_find_w - 24., main.top() + 10., list_find_w, 40.);
        self.v.floating = [
            rect(shelf.right(), strip, (s.right() - shelf.right()).max(0.), TOP_H),
            if covers && pane_mode { side } else { Rect::default() },
            if list_find { list_find_rect } else { Rect::default() },
            Rect::default(),
        ];

        if expand < 0.999 {
            // Main workspace
            match song.as_ref().filter(|_| lyrics_mode) {
                Some(song) => self.lyrics_page(ctx, main, song, 1. - expand),
                None => self.content(ctx, main, (1. - expand * 2.).max(0.), (28., 22.), (0., 0.), 1., 0.),
            }
            self.v.page_targets = self.v.right_targets.len();

            // Frosted left sidebar (flush edge-to-edge with hairline separator)
            let sb_fill = if self.extra.apple_artwork_tint {
                Color::hex(0x0a0a0d).fade(0.46)
            } else {
                Color::hex(0x0b0b0e).fade(0.92)
            };
            Panel::new("apple-sidebar", shelf)
                .padding(0.)
                .corner(0.)
                .material(Material { tint: Some(sb_fill), shadow: 0., ..Material::REGULAR })
                .show(ctx, |ui| {
                    ui.clip = ui.clip.intersect(shelf);
                    ui.opacity = 1. - expand;
                    ui.painter().fill(rect(shelf.right() - 1., shelf.top(), 1., shelf.height()), 0., Color::white(HAIRLINE));
                    if fold > 0.5 {
                        self.apple_rail(ui, shelf);
                    } else {
                        self.apple_sidebar(ui, shelf);
                    }
                });

            // Top frosted transport bar with centered playback capsule
            self.apple_top_bar(ctx, self.v.floating[0], 1. - expand);
        } else {
            self.dj_button(rect(-99., -99., 32., 32.));
        }

        if expand > 0.001 {
            let color = self.cover_color(song.as_ref().map(|t| (&t.art, t.color)));
            ctx.background().gradient(s, 0., color.lerp(Color::hex(0x0a0a0d), 0.35).fade(expand), Color::hex(0x050507).fade(expand), vec2(0., 1.));
            let right = if pane_mode { side.left() } else { s.right() };
            self.stage(ctx, Rect { min: vec2(26., strip + 16.), max: vec2(right - 26., s.bottom() - 16.) }, expand);
        }

        if pane > 0.001 {
            Panel::new("apple-inspector", side)
                .padding(0.)
                .corner(0.)
                .material(Material { tint: Some(Color::hex(0x0c0c10).fade(0.84)), shadow: 0., ..Material::REGULAR })
                .show(ctx, |ui| {
                    ui.clip = ui.clip.intersect(side);
                    ui.painter().fill(rect(side.left(), side.top(), 1., side.height()), 0., Color::white(HAIRLINE));
                    self.side_panel(ui);
                });
        }

        self.inspector_edge(ctx, side, inspector_r.filter(|_| pane > 0.99 && !covers), inspector_room);
        self.playlist_find_bar(ctx, list_find_rect, list_find, 1.);
        self.recent_searches(ctx);
        self.library_menu(ctx);
        self.more_menu(ctx, f32::MAX);
        self.pitch_popup(ctx);
    }

    fn apple_sidebar(&mut self, ui: &mut Ui, a: Rect) {
        let w = a.width();
        // Top header: Apple Music coral icon + title + collapse
        ui_variants::brand_mark(ui, sub(a, 14., 12., 24., 24.), Skin::AppleMusic);
        text(ui, sub(a, 46., 10., w - 88., 28.), tr("Apple Music"), 14.5, Weight::Bold, WHITE);
        if icon(ui, "apple-collapse", sub(a, w - 38., 10., 28., 28.), Icon::Ellipsis, tr("Settings"), self.route == Route::Settings) {
            self.visit(Route::Settings);
        }

        // Embedded search bar inside sidebar (exact Apple Music layout)
        ui.in_rect("apple-find", sub(a, 12., 48., w - 24., 34.), |ui| {
            let usual = std::mem::replace(&mut ui.ctx.theme.control_height, 34.);
            self.search_box(ui, w - 24., tr("Search"));
            ui.ctx.theme.control_height = usual;
        });

        let mut y = 92.;
        let nav: [(Icon, &str, Route, bool); 4] = [
            (Icon::Home, "Home", Route::home(), matches!(self.route, Route::Home(_))),
            (Icon::Sparkles, "What's New", Route::Releases, self.route == Route::Releases),
            (Icon::Folder, "Local files", Route::Files, self.route == Route::Files),
            (Icon::Clock, "History", Route::Listening, self.route == Route::Listening),
        ];
        for (idx, (ic, label, route, active)) in nav.into_iter().enumerate() {
            let item = sub(a, 10., y, w - 20., 33.);
            let (r, h) = hit(ui, ("apple-nav", idx), item, tr(label));
            if active || h > 0.01 {
                ui.painter().fill(item, 8., Color::white(if active { 0.13 } else { 0.07 * h }));
            }
            let tint = if active { Color::WHITE } else { Color::hex(0xd2d2d8).lerp(Color::WHITE, h) };
            ui.painter().icon(vec2(item.left() + 16., item.center().y), 17., ic, if active { accent_color() } else { tint });
            text(ui, sub(item, 34., 0., item.width() - 40., item.height()), tr(label), 13.5, if active { Weight::Semibold } else { Weight::Medium }, tint);
            if r.clicked() {
                self.visit(route);
            }
            y += 35.;
        }

        y += 8.;
        text(ui, sub(a, 16., y, w - 82., 24.), tr("Playlists"), 11.5, Weight::Bold, Color::hex(0x9a9aa2));
        if icon(ui, "apple-create", sub(a, w - 40., y - 2., 26., 26.), Icon::Plus, tr("Create playlist"), false) {
            self.popup(ui.ctx, Menu::Create);
        }
        y += 26.;

        let bottom = 52. + self.update_banner(ui, a);
        self.items(ui, Rect { min: vec2(a.left(), a.top() + y), max: vec2(a.right(), a.bottom() - bottom) }, false);

        // Bottom user profile row
        ui.painter().fill(rect(a.left() + 12., a.bottom() - 48., w - 24., 1.), 0., Color::white(HAIRLINE));
        self.me(ui, sub(a, 14., a.height() - 40., 30., 30.));
    }

    fn apple_rail(&mut self, ui: &mut Ui, a: Rect) {
        let cx = a.width() * 0.5;
        ui_variants::brand_mark(ui, sub(a, cx - 12., 12., 24., 24.), Skin::AppleMusic);
        if icon(ui, "apple-unfold", sub(a, cx - 15., 46., 30., 30.), Icon::Sidebar, tr("Open library"), false) {
            self.fold_library(false);
        }
        self.items(ui, Rect { min: vec2(a.left(), a.top() + 86.), max: a.max }, true);
    }

    fn apple_top_bar(&mut self, ctx: &mut Context, a: Rect, shown: f32) {
        region(ctx, "apple-topbar", a, |ui| {
            ui.opacity = shown;
            let bar_tint = if self.extra.apple_artwork_tint {
                Color::black(0.18)
            } else {
                Color::hex(0x0b0b0e).fade(0.88)
            };
            ui.painter().fill(a, 0., bar_tint);
            ui.painter().fill(rect(a.left(), a.bottom() - 1., a.width(), 1.), 0., Color::white(HAIRLINE));

            let w = a.width();
            // Left: history + transport controls
            self.history_buttons(ui, sub(a, 12., 11., 58., 32.));
            let transport_cx = (a.left() + 178.).min(a.center().x - 180.);
            self.transport(ui, vec2(transport_cx, a.center().y), 0.72);

            // Center: frosted Apple Music playback capsule with bottom progress line
            let cap_w = (w * 0.36).clamp(220., 400.);
            let cap = Rect::from_center_size(vec2(a.center().x, a.center().y), vec2(cap_w, 40.));
            let (cap_r, _) = hit(ui, "apple-now-capsule", cap, tr("Expand player"));
            ui.painter().fill(cap, 8., Color::white(0.08));
            ui.painter().stroke(cap, 8., 1., Color::white(0.12));
            let art = sub(cap, 4., 4., 32., 32.);
            self.now_cover(ui, art);
            if let Some(song) = self.audio.now_playing.as_ref() {
                let title = song.title.clone();
                let artist = song.artists.iter().map(|ar| ar.name.as_str()).collect::<Vec<_>>().join(", ");
                center(ui, sub(cap, 42., 4., cap.width() - 52., 18.), &title, 12., Weight::Semibold, WHITE);
                center(ui, sub(cap, 42., 20., cap.width() - 52., 15.), &artist, 10.5, Weight::Regular, MUTED);
            } else {
                center(ui, sub(cap, 42., 10., cap.width() - 52., 20.), tr("Meowtify"), 12., Weight::Medium, MUTED);
            }
            // Thin progress bar embedded along bottom edge of capsule
            let frac = if self.audio.duration_ms > 0 {
                (self.audio.position_ms as f32 / self.audio.duration_ms as f32).clamp(0., 1.)
            } else {
                0.
            };
            let track = rect(cap.left() + 36., cap.bottom() - 3., cap.width() - 36., 2.5);
            ui.painter().fill(track, 0., Color::white(0.16));
            if frac > 0.002 {
                ui.painter().fill(rect(track.left(), track.top(), track.width() * frac, 2.5), 0., Color::WHITE);
            }
            if cap_r.clicked() && !self.v.expanded {
                self.expand_player();
            } else if cap_r.secondary_clicked {
                self.song_menu(ui.ctx);
            }

            // Right: Volume + Devices + Lyrics + Queue
            let mut rx = w - 12.;
            rx -= 32.;
            if icon(ui, "apple-queue", sub(a, rx, 11., 32., 32.), Icon::MusicQueue, tr("Queue"), self.v.pane == Pane::Queue) {
                self.flip(Pane::Queue);
            }
            rx -= 34.;
            let lyrics_on = self.v.lyrics_open || self.v.pane == Pane::Lyrics;
            if icon(ui, "apple-lyrics", sub(a, rx, 11., 32., 32.), Icon::Lyrics, tr("Lyrics"), lyrics_on) {
                self.v.lyrics_open = !lyrics_on;
                if !self.v.lyrics_open && self.v.pane == Pane::Lyrics {
                    self.v.pane = Pane::None;
                }
            }
            rx -= 34.;
            self.pitch_bar_button(ui, sub(a, rx, 11., 32., 32.));
            rx -= 34.;
            if icon(ui, "apple-devices", sub(a, rx, 11., 32., 32.), Icon::Cast, tr("Devices"), self.v.pane == Pane::Connect) {
                self.flip(Pane::Connect);
            }
            let vol_w = 88f32.min((rx - (cap.right() - a.left()) - 20.).max(54.));
            if vol_w >= 54. {
                self.volume(ui, sub(a, rx - vol_w - 8., 11., vol_w, 32.));
            }
        });
    }
}
