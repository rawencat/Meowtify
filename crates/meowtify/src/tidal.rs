//! 1:1 TIDAL desktop layout: pitch-black canvas, hairline dividers, 4-diamond sidebar,
//! clean square artwork, white Play / dark Shuffle pills, and bottom bar with teal quality badge.
use super::*;
use menus::Menu;
use rust_glass::geometry::lerp;
use shell::{PAGE_MIN, RAIL, SLIDE};

const TOP_H: f32 = 54.;
const BAR_H: f32 = 76.;
const SIDE_W: f32 = 246.;
const HAIRLINE: f32 = 0.09;
const TIDAL_TEAL: Color = Color::hex(0x39e5e5);

impl Desk {
    pub(crate) fn tidal_layout(&mut self, ctx: &mut Context) {
        let s = ctx.screen;
        self.v.library_typing = false;
        self.v.playlist_find_typing = false;
        let strip = if self.v.fullscreen { 0. } else { chrome::top_inset(34.) };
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
        let bottom = s.bottom() - BAR_H * (1. - expand);
        let shelf = rect(0., strip, shelf_w, bottom - strip);
        let side = rect(s.right() - side_w * pane, strip + TOP_H, side_w, (bottom - strip - TOP_H).max(0.));
        let covers = s.width() - shelf_w - side_w < PAGE_MIN;
        let main_right = if covers { s.right() } else { side.left() };
        let main = Rect { min: vec2(shelf.right() + 1., strip + TOP_H), max: vec2(main_right, bottom) };

        let list_find = self.v.playlist_find_open && self.can_find() && expand < 0.5 && !lyrics_mode;
        let list_find_w = (main.width() - 48.).clamp(240., 460.);
        let list_find_rect = rect(main.left() + 24., main.top() + 10., list_find_w, 40.);
        self.v.floating = [
            rect(0., bottom, s.width(), BAR_H),
            if covers && pane_mode { side } else { Rect::default() },
            if list_find { list_find_rect } else { Rect::default() },
            Rect::default(),
        ];

        // Main workspace
        if expand < 0.999 {
            match song.as_ref().filter(|_| lyrics_mode) {
                Some(song) => self.lyrics_page(ctx, main, song, 1. - expand),
                None => self.content(ctx, main, (1. - expand * 2.).max(0.), (26., 22.), (0., 0.), 1., 0.),
            }
            self.page_panel(ctx, main, 1. - expand);
            self.profile_sticky(ctx, main, 1. - expand);
            self.v.page_targets = self.v.right_targets.len();

            // Flush pitch-black left sidebar with 1px hairline border
            let sb_id = Id::new("tidal-sidebar");
            let sb_layer = ctx.layer(sb_id, Order::Bar);
            let mut sb_ui = Ui::new(ctx, sb_layer, sb_id, shelf);
            sb_ui.clip = shelf;
            sb_ui.opacity = 1. - expand;
            sb_ui.painter().fill(shelf, 0., Color::hex(0x050506));
            sb_ui.painter().fill(rect(shelf.right() - 1., shelf.top(), 1., shelf.height()), 0., Color::white(HAIRLINE));
            if fold > 0.5 {
                self.tidal_rail(&mut sb_ui, shelf);
            } else {
                self.tidal_sidebar(&mut sb_ui, shelf);
            }

            // Minimal top bar: circular `< >` left, rounded dark Search + Settings gear right
            self.tidal_top_bar(ctx, rect(shelf.right() + 1., strip, (s.right() - shelf.right() - 1.).max(0.), TOP_H), 1. - expand);

            // Docked bottom player bar with top hairline
            let bar = self.v.floating[0];
            region(ctx, "tidal-player", bar, |ui| {
                ui.opacity = 1. - expand;
                ui.painter().fill(bar, 0., Color::hex(0x000000));
                ui.painter().fill(rect(bar.left(), bar.top(), bar.width(), 1.), 0., Color::white(HAIRLINE));
                self.tidal_player_bar(ui, bar);
            });
        } else {
            self.dj_button(rect(-99., -99., 32., 32.));
        }

        if expand > 0.001 {
            let color = self.cover_color(song.as_ref().map(|t| (&t.art, t.color)));
            ctx.background().gradient(s, 0., color.lerp(Color::BLACK, 0.45).fade(expand), Color::BLACK.fade(expand), vec2(0., 1.));
            let right = if pane_mode { side.left() } else { s.right() };
            self.stage(ctx, Rect { min: vec2(24., strip + 16.), max: vec2(right - 24., s.bottom() - 16.) }, expand);
        }

        if pane > 0.001 {
            let p_id = Id::new("tidal-inspector");
            let p_layer = ctx.layer(p_id, Order::Bar);
            let mut p_ui = Ui::new(ctx, p_layer, p_id, side);
            p_ui.clip = side;
            p_ui.painter().fill(side, 0., Color::hex(0x08080a));
            p_ui.painter().fill(rect(side.left(), side.top(), 1., side.height()), 0., Color::white(HAIRLINE));
            self.side_panel(&mut p_ui);
        }

        self.inspector_edge(ctx, side, inspector_r.filter(|_| pane > 0.99 && !covers), inspector_room);
        self.playlist_find_bar(ctx, list_find_rect, list_find, 1.);
        self.recent_searches(ctx);
        self.library_menu(ctx);
        self.more_menu(ctx, f32::MAX);
        self.pitch_popup(ctx);
    }

    fn tidal_top_bar(&mut self, ctx: &mut Context, a: Rect, shown: f32) {
        region(ctx, "tidal-topbar", a, |ui| {
            ui.opacity = shown;
            let w = a.width();
            self.history_buttons(ui, sub(a, 18., 11., 68., 32.));
            let mut rx = w - 18.;
            rx -= 34.;
            if icon(ui, "tidal-settings", sub(a, rx, 10., 34., 34.), Icon::Gear, tr("Settings"), self.route == Route::Settings) {
                self.visit(Route::Settings);
            }
            rx -= 40.;
            self.me(ui, sub(a, rx, 11., 32., 32.));
            let search_w = (w * 0.28).clamp(180., 300.);
            let sx = (rx - search_w - 14.).max(100.);
            ui.in_rect("tidal-find", sub(a, sx, 9., search_w, 36.), |ui| {
                let usual = std::mem::replace(&mut ui.ctx.theme.control_height, 36.);
                self.search_box(ui, search_w, tr("Search"));
                ui.ctx.theme.control_height = usual;
            });
        });
    }

    fn tidal_sidebar(&mut self, ui: &mut Ui, a: Rect) {
        let w = a.width();
        // Top header: 4-diamond TIDAL mark + collapse sidebar icon
        ui_variants::brand_mark(ui, sub(a, 16., 12., 28., 28.), Skin::Tidal);
        if icon(ui, "tidal-collapse", sub(a, w - 42., 10., 30., 30.), Icon::Sidebar, tr("Collapse sidebar"), false) {
            self.fold_library(true);
        }

        // Primary nav items (real routes only)
        let mut y = 52.;
        let nav: [(Icon, &str, Route, bool); 4] = [
            (Icon::Music, "Home", Route::home(), matches!(self.route, Route::Home(_))),
            (Icon::Bell, "What's New", Route::Releases, self.route == Route::Releases),
            (Icon::Search, "Explore", Route::Search(String::new()), matches!(self.route, Route::Search(_))),
            (Icon::Library, "Collection", Route::Library(String::new()), matches!(self.route, Route::Library(_))),
        ];
        for (idx, (ic, label, route, active)) in nav.into_iter().enumerate() {
            let item = sub(a, 10., y, w - 20., 36.);
            let (r, h) = hit(ui, ("tidal-nav", idx), item, tr(label));
            if active || h > 0.01 {
                let fill = if active { Color::hex(0x1f1f22) } else { Color::white(0.06 * h) };
                ui.painter().fill(item, 6., fill);
            }
            let tint = if active { Color::WHITE } else { Color::hex(0xb0b0b5).lerp(Color::WHITE, h) };
            ui.painter().icon(vec2(item.left() + 18., item.center().y), 19., ic, tint);
            text(ui, sub(item, 38., 0., item.width() - 46., item.height()), tr(label), 13.5, if active { Weight::Bold } else { Weight::Medium }, tint);
            if r.clicked() {
                self.visit(route);
            }
            y += 38.;
        }

        // Hairline divider
        y += 8.;
        ui.painter().fill(rect(a.left() + 14., a.top() + y, w - 28., 1.), 0., Color::white(HAIRLINE));
        y += 10.;

        // All playlists header + Create + Sort
        text(ui, sub(a, 16., y, w - 92., 28.), tr("All playlists"), 12., Weight::Semibold, Color::hex(0x8c8c92));
        if icon(ui, "tidal-create", sub(a, w - 68., y, 28., 28.), Icon::Plus, tr("Create playlist"), false) {
            self.popup(ui.ctx, Menu::Create);
        }
        self.sort_button(ui, sub(a, w - 38., y, 28., 28.), tr("Sort and view"));
        y += 32.;

        let bottom = self.update_banner(ui, a);
        self.items(ui, Rect { min: vec2(a.left(), a.top() + y), max: vec2(a.right(), a.bottom() - bottom) }, false);
    }

    fn tidal_rail(&mut self, ui: &mut Ui, a: Rect) {
        let cx = a.width() * 0.5;
        ui_variants::brand_mark(ui, sub(a, cx - 14., 12., 28., 28.), Skin::Tidal);
        if icon(ui, "tidal-unfold", sub(a, cx - 16., 48., 32., 32.), Icon::Sidebar, tr("Open library"), false) {
            self.fold_library(false);
        }
        let shift = self.spotify_rail_download(ui, a);
        self.items(ui, Rect { min: vec2(a.left(), a.top() + 90. + shift), max: a.max }, true);
    }

    fn tidal_player_bar(&mut self, ui: &mut Ui, a: Rect) {
        self.player_wheel(ui, a);
        let speaking = self.audio.now_playing.as_ref().is_some_and(|t| t.narration.is_some());
        if speaking {
            self.v.seek = None;
        }
        let w = a.width();
        let right_tools_w = 320f32.min(w * 0.34);
        let center_w = (w * 0.40).clamp(240., 620.).min((w - right_tools_w - 250.).max(200.));
        let center_x = (w * 0.5).min(w - right_tools_w - center_w * 0.5 - 12.);

        // Left: sharp square artwork + title/artist
        let art = sub(a, 14., 15., 46., 46.);
        self.now_cover(ui, art);
        let r = hit(ui, "tidal-expand", art, tr("Expand player")).0;
        if r.clicked() && !self.v.expanded {
            self.expand_player();
        } else if r.secondary_clicked {
            self.song_menu(ui.ctx);
        }
        self.track_line_tempo(ui, sub(a, 70., 16., (center_x - center_w * 0.5 - 82.).max(80.), 44.), 13.5, None);

        // Center: transport controls + thin white progress bar
        self.transport(ui, vec2(a.left() + center_x, a.top() + 26.), 0.76);
        if !speaking {
            self.progress(ui, sub(a, center_x - center_w * 0.5, 44., center_w, 28.));
        }

        // Right: controls + signature TIDAL teal quality pill
        let badge_text = playback::player_quality_line(None, &self.audio.format_label)
            .unwrap_or_else(|| "HIGH".to_string());
        let badge_w = (ui.ctx.measure(&badge_text, 10.5, Weight::Bold).x + 20.).clamp(60., 136.);
        let badge_r = sub(a, w - badge_w - 14., 25., badge_w, 24.);
        ui.painter().fill(badge_r, 4., Color::hex(0x0d2b2e));
        ui.painter().stroke(badge_r, 4., 1., TIDAL_TEAL.fade(0.75));
        center(ui, badge_r, &badge_text, 10.5, Weight::Bold, TIDAL_TEAL);

        let vol_w = 96f32.min((right_tools_w - badge_w - 120.).max(64.));
        let vx = badge_r.left() - vol_w - 12. - a.left();
        self.volume(ui, sub(a, vx, 21., vol_w, 34.));
        let mut tx = vx - 38.;
        self.pitch_bar_button(ui, sub(a, tx, 21., 34., 34.));
        tx -= 36.;
        if icon(ui, "tidal-devices", sub(a, tx, 21., 34., 34.), Icon::Connect, tr("Devices"), self.v.pane == Pane::Connect) {
            self.flip(Pane::Connect);
        }
        tx -= 36.;
        if icon(ui, "tidal-queue", sub(a, tx, 21., 34., 34.), Icon::MusicQueue, tr("Queue"), self.v.pane == Pane::Queue) {
            self.flip(Pane::Queue);
        }
        tx -= 36.;
        let lyrics_on = self.v.lyrics_open || self.v.pane == Pane::Lyrics;
        if icon(ui, "tidal-lyrics", sub(a, tx, 21., 34., 34.), Icon::Mic, tr("Lyrics"), lyrics_on) {
            self.v.lyrics_open = !lyrics_on;
            if !self.v.lyrics_open && self.v.pane == Pane::Lyrics {
                self.v.pane = Pane::None;
            }
        }
    }
}
