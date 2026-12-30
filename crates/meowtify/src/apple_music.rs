//! Apple Music desktop layout: frosted translucent left sidebar with coral icons,
//! clean unclipped canvas, and floating bottom glass playback capsule.
use super::*;
use menus::Menu;
use rust_glass::geometry::lerp;
use shell::{PAGE_MIN, RAIL, SLIDE};

const SIDE_W: f32 = 248.;
const PILL_H: f32 = 58.;
const PILL_BOTTOM: f32 = 16.;
const HAIRLINE: f32 = 0.08;
const APPLE_RED: Color = Color::hex(0xfa2d48);

fn apple_vol_popup_id() -> Id {
    Id::new("apple-vol-popup")
}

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
        let side = rect(s.right() - side_w * pane, strip, side_w, (s.bottom() - strip).max(0.));
        let covers = s.width() - shelf_w - side_w < PAGE_MIN;
        let main_right = if covers { s.right() } else { side.left() };
        let main = Rect { min: vec2(shelf.right() + 1., strip), max: vec2(main_right, s.bottom()) };

        let pill_w = (main.width() - 48.).clamp(440., 760.).min((main.width() - 24.).max(320.));
        let pill_rect = rect(
            main.center().x - pill_w * 0.5,
            main.bottom() - PILL_BOTTOM - PILL_H,
            pill_w,
            PILL_H,
        );
        let list_find = self.v.playlist_find_open && self.can_find() && expand < 0.5 && !lyrics_mode;
        let list_find_w = (main.width() - 160.).clamp(240., 420.);
        let list_find_rect = rect(main.right() - list_find_w - 58., main.top() + 10., list_find_w, 38.);
        self.v.floating = [
            pill_rect,
            if covers && pane_mode { side } else { Rect::default() },
            if list_find { list_find_rect } else { Rect::default() },
            Rect::default(),
        ];

        if expand < 0.999 {
            // Unclipped main workspace: top inset clears floating nav chevrons, bottom clears floating pill
            match song.as_ref().filter(|_| lyrics_mode) {
                Some(song) => self.lyrics_page(ctx, Rect { min: main.min + vec2(0., 48.), max: vec2(main.max.x, pill_rect.top() - 12.) }, song, 1. - expand),
                None => self.content(ctx, main, (1. - expand * 2.).max(0.), (56., 96.), (0., 30.), 1., 0.),
            }
            self.v.page_targets = self.v.right_targets.len();

            // Subtle floating nav controls in top corners (no solid bar covering playlist artwork)
            self.apple_floating_nav(ctx, main, 1. - expand);

            // Frosted left sidebar (flush edge-to-edge with hairline separator)
            let sb_fill = if self.extra.apple_artwork_tint {
                Color::hex(0x0c0c10).fade(0.56)
            } else {
                Color::hex(0x111114).fade(0.94)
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

            // Floating bottom glass playback capsule (Apple Music web/desktop 1:1 style)
            self.apple_bottom_pill(ctx, pill_rect, 1. - expand);
        } else {
            self.dj_button(rect(-99., -99., 32., 32.));
        }

        if expand > 0.001 {
            let color = self.cover_color(song.as_ref().map(|t| (&t.art, t.color)));
            let top = if self.extra.apple_artwork_tint {
                color.lerp(Color::hex(0x0d0d10), 0.30).fade(expand)
            } else {
                color.lerp(Color::hex(0x09090b), 0.55).fade(expand)
            };
            ctx.background().gradient(s, 0., top, Color::hex(0x050507).fade(expand), vec2(0.15, 1.));
            let right = if pane_mode { side.left() } else { s.right() };
            self.stage(ctx, Rect { min: vec2(26., strip + 16.), max: vec2(right - 26., s.bottom() - 16.) }, expand);
        }

        if pane > 0.001 {
            Panel::new("apple-inspector", side)
                .padding(0.)
                .corner(0.)
                .material(Material { tint: Some(Color::hex(0x0d0d11).fade(0.88)), shadow: 0., ..Material::REGULAR })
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
        // Top header: Apple Music coral badge + crisp "music" wordmark
        ui_variants::brand_mark(ui, sub(a, 14., 12., 24., 24.), Skin::AppleMusic);
        text(ui, sub(a, 46., 8., w - 92., 30.), "music", 19., Weight::Bold, WHITE);
        if icon(ui, "apple-fold", sub(a, w - 38., 11., 26., 26.), Icon::Sidebar, tr("Collapse library"), false) {
            self.fold_library(true);
        }

        // Embedded dark rounded search field directly under branding
        ui.in_rect("apple-find", sub(a, 12., 48., w - 24., 34.), |ui| {
            let usual = std::mem::replace(&mut ui.ctx.theme.control_height, 34.);
            self.search_box(ui, w - 24., tr("Search"));
            ui.ctx.theme.control_height = usual;
        });

        let mut y = 94.;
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
                ui.painter().fill(item, 8., Color::white(if active { 0.12 } else { 0.06 * h }));
            }
            let icon_tint = if active { APPLE_RED } else { APPLE_RED.fade(0.86).lerp(Color::WHITE, h * 0.12) };
            let txt_tint = if active { Color::WHITE } else { Color::hex(0xd8d8de).lerp(Color::WHITE, h) };
            ui.painter().icon(vec2(item.left() + 16., item.center().y), 17., ic, icon_tint);
            text(ui, sub(item, 35., 0., item.width() - 41., item.height()), tr(label), 13.5, if active { Weight::Semibold } else { Weight::Medium }, txt_tint);
            if r.clicked() {
                self.visit(route);
            }
            y += 35.;
        }

        y += 10.;
        text(ui, sub(a, 16., y, w - 82., 24.), tr("Playlists"), 11.5, Weight::Bold, Color::hex(0x9a9aa2));
        if icon(ui, "apple-create", sub(a, w - 40., y - 2., 26., 26.), Icon::Plus, tr("Create playlist"), false) {
            self.popup(ui.ctx, Menu::Create);
        }
        y += 26.;

        let bottom = 52. + self.update_banner(ui, a);
        self.items(ui, Rect { min: vec2(a.left(), a.top() + y), max: vec2(a.right(), a.bottom() - bottom) }, false);

        // Bottom profile row + crisp Settings gear icon
        ui.painter().fill(rect(a.left() + 12., a.bottom() - 48., w - 24., 1.), 0., Color::white(HAIRLINE));
        self.me(ui, sub(a, 14., a.height() - 40., 30., 30.));
        if icon(
            ui,
            "apple-settings",
            sub(a, w - 42., a.height() - 41., 32., 32.),
            Icon::Gear,
            tr("Settings"),
            self.route == Route::Settings,
        ) {
            self.visit(Route::Settings);
        }
    }

    fn apple_rail(&mut self, ui: &mut Ui, a: Rect) {
        let cx = a.width() * 0.5;
        ui_variants::brand_mark(ui, sub(a, cx - 12., 12., 24., 24.), Skin::AppleMusic);
        if icon(ui, "apple-unfold", sub(a, cx - 15., 46., 30., 30.), Icon::Sidebar, tr("Open library"), false) {
            self.fold_library(false);
        }
        self.items(ui, Rect { min: vec2(a.left(), a.top() + 86.), max: vec2(a.right(), a.bottom() - 50.) }, true);
        if icon(
            ui,
            "apple-rail-settings",
            sub(a, cx - 15., a.height() - 40., 30., 30.),
            Icon::Gear,
            tr("Settings"),
            self.route == Route::Settings,
        ) {
            self.visit(Route::Settings);
        }
    }

    /// Subtle floating history chevrons (left) and Connect Devices trigger (right) — no opaque bar.
    fn apple_floating_nav(&mut self, ctx: &mut Context, main: Rect, shown: f32) {
        let nav_rect = rect(main.left() + 14., main.top() + 10., 64., 32.);
        let id_l = Id::new("apple-float-nav");
        let layer_l = ctx.layer(id_l, Order::Bar);
        let mut ui_l = Ui::new(ctx, layer_l, id_l, nav_rect);
        ui_l.opacity = shown;
        ui_l.painter().fill(nav_rect, Corner::Capsule, Color::black(0.32));
        ui_l.painter().stroke(nav_rect, Corner::Capsule, 1., Color::white(0.08));
        self.history_buttons(&mut ui_l, sub(nav_rect, 3., 0., 58., 32.));

        let dev_rect = rect(main.right() - 46., main.top() + 10., 32., 32.);
        let id_r = Id::new("apple-float-dev");
        let layer_r = ctx.layer(id_r, Order::Bar);
        let mut ui_r = Ui::new(ctx, layer_r, id_r, dev_rect);
        ui_r.opacity = shown;
        ui_r.painter().fill(dev_rect, Corner::Capsule, Color::black(0.32));
        ui_r.painter().stroke(dev_rect, Corner::Capsule, 1., Color::white(0.08));
        if icon(&mut ui_r, "apple-devices", dev_rect, Icon::Cast, tr("Devices"), self.v.pane == Pane::Connect) {
            self.flip(Pane::Connect);
        }
    }

    /// Floating Apple Music bottom capsule matching the web/desktop reference:
    /// left transport cluster, center cover + title/artist-album + thin scrub bar,
    /// right Speed/FX + Lyrics + Queue + Speaker (with clean popup volume slider).
    fn apple_bottom_pill(&mut self, ctx: &mut Context, a: Rect, shown: f32) {
        let pill_fill = if self.extra.apple_artwork_tint {
            Color::hex(0x202026).fade(0.76)
        } else {
            Color::hex(0x1f1f24).fade(0.90)
        };
        let mut vol_btn_rect = Rect::default();
        let vol_id = apple_vol_popup_id();
        Panel::new("apple-bottom-pill", a)
            .order(Order::Bar)
            .padding(0.)
            .corner(Corner::Capsule)
            .material(Material { tint: Some(pill_fill), shadow: 0.34, ..Material::REGULAR })
            .show(ctx, |ui| {
                ui.opacity = shown;
                ui.painter().stroke(a, Corner::Capsule, 1., Color::white(0.14));
                self.player_wheel(ui, a);

                let w = a.width();
                let cy = a.center().y;
                let left_w = if w < 540. { 142. } else { 164. };
                let right_w = if w < 540. { 114. } else { 136. };

                // Left transport cluster (no circle around play — pure white Apple Music glyphs)
                let st = self.audio.clone();
                let repeat_ic = match st.repeat {
                    RepeatMode::Track => Icon::RepeatOne,
                    _ => Icon::Repeat,
                };
                let step = if w < 540. { 26. } else { 30. };
                let lx = a.left() + 18.;
                let controls: [(Icon, &str, bool, f32); 5] = [
                    (Icon::Shuffle, tr("Shuffle"), st.shuffle, 15.),
                    (Icon::SkipBack, tr("Previous"), false, 16.),
                    (if st.is_playing() { Icon::Pause } else { Icon::Play }, if st.is_playing() { tr("Pause") } else { tr("Play") }, false, 19.),
                    (Icon::SkipForward, tr("Next"), false, 16.),
                    (repeat_ic, tr("Repeat"), st.repeat != RepeatMode::Off, 15.),
                ];
                for (i, (ic, tip, active, sz)) in controls.into_iter().enumerate() {
                    let br = Rect::from_center_size(vec2(lx + i as f32 * step + 12., cy), Vec2::splat(28.));
                    let (r, hv) = hit(ui, ("apple-ctl", i), br, tip);
                    if hv > 0.01 {
                        ui.painter().fill(br, Corner::Capsule, Color::white(0.08 * hv));
                    }
                    let tint = if active { APPLE_RED } else { Color::hex(0xe4e4e9).lerp(Color::WHITE, hv) };
                    ui.painter().icon(br.center(), sz, ic, tint);
                    if r.clicked() {
                        match i {
                            0 => self.toggle_shuffle_active(),
                            1 => self.skip(-1),
                            2 => self.toggle(),
                            3 => self.skip(1),
                            _ => self.cycle_repeat_active(),
                        }
                    }
                }

                // Center track box + bottom scrub line
                let mid_l = a.left() + left_w;
                let mid_r = a.right() - right_w;
                let mid_w = (mid_r - mid_l).max(120.);
                let track_box = rect(mid_l, a.top() + 6., mid_w, a.height() - 12.);
                let art_r = sub(track_box, 0., (track_box.height() - 38.) * 0.5 - 2., 38., 38.);
                self.now_cover(ui, art_r);

                let more_r = rect(track_box.right() - 26., track_box.center().y - 14., 26., 26.);
                let text_l = art_r.right() + 10.;
                let text_w = (more_r.left() - text_l - 6.).max(40.);
                let hit_r = rect(art_r.left(), track_box.top(), (more_r.left() - art_r.left()).max(40.), track_box.height() - 8.);
                let (cap_r, _) = hit(ui, "apple-pill-track", hit_r, tr("Expand player"));
                if let Some(song) = st.now_playing.as_ref() {
                    let title = item_title(&song.uri, &song.title);
                    let artist = song.artists.iter().map(|ar| ar.name.as_str()).collect::<Vec<_>>().join(", ");
                    let sub_line = match song.album.as_ref().map(|al| al.name.as_str()).filter(|n| !n.is_empty()) {
                        Some(al) if !artist.is_empty() => format!("{artist} — {al}"),
                        _ => artist,
                    };
                    let t_rect = rect(text_l, track_box.top() + 3., text_w, 18.);
                    if song.explicit {
                        let tw = ui.ctx.measure(title, 12.5, Weight::Semibold).x.min(text_w - 18.);
                        text(ui, rect(t_rect.left(), t_rect.top(), tw + 2., 18.), title, 12.5, Weight::Semibold, WHITE);
                        explicit_badge(ui, rect(t_rect.left() + tw + 4., t_rect.top() + 1., 14., 16.));
                    } else {
                        text(ui, t_rect, title, 12.5, Weight::Semibold, WHITE);
                    }
                    text(ui, rect(text_l, track_box.top() + 20., text_w, 16.), &sub_line, 11., Weight::Regular, Color::hex(0xa2a2aa));
                } else {
                    text(ui, rect(text_l, track_box.top() + 11., text_w, 18.), tr("Meowtify"), 12.5, Weight::Medium, MUTED);
                }
                if cap_r.clicked() && !self.v.expanded {
                    self.expand_player();
                } else if cap_r.secondary_clicked {
                    self.song_menu(ui.ctx);
                }

                if icon(ui, "apple-pill-more", more_r, Icon::Ellipsis, tr("More options"), false) {
                    self.song_menu(ui.ctx);
                }

                // Thin interactive progress line along bottom edge of center track block
                let duration = st.duration_ms.max(1);
                let live_frac = if st.duration_ms > 0 {
                    (st.position_ms as f32 / duration as f32).clamp(0., 1.)
                } else {
                    0.
                };
                let frac = self.v.seek.unwrap_or(live_frac).clamp(0., 1.);
                let scrub_hit = rect(art_r.left(), a.bottom() - 12., track_box.width(), 12.);
                let sr = ui.ctx.interact(ui.make_id("apple-pill-seek"), scrub_hit, ui.clip, ui.layer, Sense::Drag);
                let line_h = if sr.hovered || sr.held { 4. } else { 2.5 };
                let bar_y = a.bottom() - 5. - line_h * 0.5;
                let track_line = rect(art_r.left(), bar_y, track_box.width(), line_h);
                ui.painter().fill(track_line, Corner::Capsule, Color::white(0.18));
                if frac > 0.001 {
                    ui.painter().fill(
                        rect(track_line.left(), track_line.top(), track_line.width() * frac, line_h),
                        Corner::Capsule,
                        Color::WHITE,
                    );
                }
                if let Some(p) = sr.pointer.filter(|_| (sr.hovered || sr.held) && st.duration_ms > 0) {
                    let p_frac = ((p.x - track_line.left()) / track_line.width().max(1.)).clamp(0., 1.);
                    if sr.held || sr.pressed {
                        self.v.seek = Some(p_frac);
                    }
                    if sr.hovered && !sr.held {
                        tooltip(ui.ctx, sr.id, rect(p.x, scrub_hit.top(), 1., scrub_hit.height()), &format_ms((duration as f32 * p_frac) as u64));
                    }
                }
                if sr.released && st.duration_ms > 0 {
                    let target_frac = self.v.seek.take().unwrap_or(frac);
                    self.seek_active((duration as f32 * target_frac) as u64);
                }

                // Right cluster: Speed & FX, Lyrics, Queue, Speaker (popup slider — zero overlapping %)
                let r_step = if w < 540. { 26. } else { 30. };
                let mut rx = a.right() - 16. - 28.;
                let remote = self.remote_target().map(str::to_owned);
                let locked = self.remote_volume_locked();
                let cur_vol = remote
                    .as_deref()
                    .and_then(|id| self.v.connect_volume.as_ref().filter(|rv| rv.target == id).map(|rv| rv.value))
                    .unwrap_or(self.audio.volume);
                let spk_ic = if cur_vol <= 0.001 {
                    Icon::VolumeX
                } else if cur_vol < 0.5 {
                    Icon::VolumeLow
                } else {
                    Icon::Volume
                };
                vol_btn_rect = Rect::from_center_size(vec2(rx + 14., cy), Vec2::splat(28.));
                let vol_open = ui.ctx.popup_open(vol_id);
                let spk_clicked = ui.add_enabled(!locked, |ui| {
                    icon(ui, "apple-vol-btn", vol_btn_rect, spk_ic, tr("Volume"), vol_open)
                });
                if spk_clicked {
                    ui.ctx.toggle_popup(vol_id);
                }

                rx -= r_step;
                let q_rect = Rect::from_center_size(vec2(rx + 14., cy), Vec2::splat(28.));
                if icon(ui, "apple-queue", q_rect, Icon::MusicQueue, tr("Queue"), self.v.pane == Pane::Queue) {
                    self.flip(Pane::Queue);
                }

                rx -= r_step;
                let l_rect = Rect::from_center_size(vec2(rx + 14., cy), Vec2::splat(28.));
                let lyrics_on = self.v.lyrics_open || self.v.pane == Pane::Lyrics;
                if lyrics_on {
                    ui.painter().fill(l_rect, 7., APPLE_RED.fade(0.24));
                }
                if icon(ui, "apple-lyrics", l_rect, Icon::Lyrics, tr("Lyrics"), lyrics_on) {
                    self.v.lyrics_open = !lyrics_on;
                    if !self.v.lyrics_open && self.v.pane == Pane::Lyrics {
                        self.v.pane = Pane::None;
                    }
                }

                rx -= r_step;
                let fx_rect = Rect::from_center_size(vec2(rx + 14., cy), Vec2::splat(28.));
                self.pitch_bar_button(ui, fx_rect);
            });

        // Clean floating volume popup directly above the speaker icon (never overlaps icon!)
        if ctx.popup_open(vol_id) && shown > 0.5 && vol_btn_rect.width() > 0. {
            let pop = rect(
                (vol_btn_rect.center().x - 86.).clamp(ctx.screen.left() + 12., ctx.screen.right() - 184.),
                vol_btn_rect.top() - 56.,
                172.,
                46.,
            );
            let mut close = false;
            Panel::new("apple-vol-panel", pop)
                .order(Order::Popup)
                .padding(8.)
                .corner(14.)
                .material(Material { tint: Some(Color::hex(0x222228).fade(0.94)), shadow: 0.25, ..Material::REGULAR })
                .show(ctx, |ui| {
                    ui.painter().stroke(pop, 14., 1., Color::white(0.14));
                    self.volume(ui, sub(pop, 8., 7., pop.width() - 16., 32.));
                });
            if ctx.input.pressed
                && ctx.input.pointer.is_some_and(|p| !pop.contains(p) && !vol_btn_rect.contains(p))
            {
                close = true;
            }
            if close {
                ctx.close_popups();
            }
        }
    }
}
