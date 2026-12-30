//! Authentic Apple Music desktop/web layout:
//! - Matte `#252528` sidebar with white `music` branding, coral outline nav icons,
//!   Library section, and clean text-only Playlists list (zero Spotify thumbnails/subtitles).
//! - Matte `#1f1f1f` main canvas (or optional artwork tint glow).
//! - Dedicated `Home` page with tall `Top Picks for You` portrait cards + clean square shelves.
//! - Floating bottom frosted playback capsule matching Apple Music web/desktop 1:1.
use super::*;
use menus::Menu;
use rust_glass::geometry::lerp;
use shell::{PAGE_MIN, RAIL, SLIDE};
use std::hash::Hash;

const SIDE_W: f32 = 248.;
const PILL_H: f32 = 58.;
const PILL_BOTTOM: f32 = 16.;
const HAIRLINE: f32 = 0.08;
const APPLE_RED: Color = Color::hex(0xfa2d48);
const SIDE_BG: Color = Color::hex(0x252528);
const PILL_BG: Color = Color::hex(0x2b2b2f);

fn apple_vol_popup_id() -> Id {
    Id::new("apple-vol-popup")
}

impl Desk {
    pub(crate) fn apple_music_layout(&mut self, ctx: &mut Context) {
        let s = ctx.screen;
        self.v.library_typing = false;
        self.v.playlist_find_typing = false;
        let strip = if self.v.fullscreen { 0. } else { chrome::top_inset(28.) };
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

        let pill_w = (main.width() - 64.).clamp(460., 680.).min((main.width() - 24.).max(320.));
        let pill_rect = rect(
            main.center().x - pill_w * 0.5,
            main.bottom() - PILL_BOTTOM - PILL_H,
            pill_w,
            PILL_H,
        );
        let list_find = self.v.playlist_find_open && self.can_find() && expand < 0.5 && !lyrics_mode;
        let list_find_w = (main.width() - 180.).clamp(240., 400.);
        let list_find_rect = rect(main.right() - list_find_w - 92., main.top() + 10., list_find_w, 36.);
        self.v.floating = [
            pill_rect,
            if covers && pane_mode { side } else { Rect::default() },
            if list_find { list_find_rect } else { Rect::default() },
            Rect::default(),
        ];

        if expand < 0.999 {
            // Unclipped matte canvas with room above for floating nav and below for floating capsule
            match song.as_ref().filter(|_| lyrics_mode) {
                Some(song) => self.lyrics_page(ctx, Rect { min: main.min + vec2(0., 46.), max: vec2(main.max.x, pill_rect.top() - 12.) }, song, 1. - expand),
                None => self.content(ctx, main, (1. - expand * 2.).max(0.), (52., 96.), (0., 28.), 1., 0.),
            }
            self.v.page_targets = self.v.right_targets.len();

            // Subtle floating nav chevrons (top-left) and Speed/FX + Devices capsule (top-right)
            self.apple_floating_nav(ctx, main, 1. - expand);

            // Authentic matte Apple Music left sidebar
            let sb_fill = if self.extra.apple_artwork_tint {
                Color::hex(0x202023).fade(0.76)
            } else {
                SIDE_BG.fade(0.98)
            };
            let sb_id = Id::new("apple-sidebar");
            let sb_layer = ctx.layer(sb_id, Order::Bar);
            let mut sb_ui = Ui::new(ctx, sb_layer, sb_id, shelf);
            sb_ui.clip = shelf;
            sb_ui.opacity = 1. - expand;
            sb_ui.painter().fill(shelf, 0., sb_fill);
            sb_ui.painter().fill(rect(shelf.right() - 1., shelf.top(), 1., shelf.height()), 0., Color::white(HAIRLINE));
            if fold > 0.5 {
                self.apple_rail(&mut sb_ui, shelf);
            } else {
                self.apple_sidebar(&mut sb_ui, shelf);
            }

            // Floating bottom playback capsule (exact Apple Music web/desktop layout)
            self.apple_bottom_pill(ctx, pill_rect, 1. - expand);
        } else {
            self.dj_button(rect(-99., -99., 32., 32.));
        }

        if expand > 0.001 {
            let color = self.cover_color(song.as_ref().map(|t| (&t.art, t.color)));
            let top = color.lerp(Color::hex(0x1f1f22), if self.extra.apple_artwork_tint { 0.25 } else { 0.45 }).fade(expand);
            ctx.background().gradient(s, 0., top, Color::hex(0x111113).fade(expand), vec2(0.15, 1.));
            let right = if pane_mode { side.left() } else { s.right() };
            self.stage(ctx, Rect { min: vec2(26., strip + 16.), max: vec2(right - 26., s.bottom() - 16.) }, expand);
        }

        if pane > 0.001 {
            let p_id = Id::new("apple-inspector");
            let p_layer = ctx.layer(p_id, Order::Bar);
            let mut p_ui = Ui::new(ctx, p_layer, p_id, side);
            p_ui.clip = side;
            p_ui.painter().fill(side, 0., Color::hex(0x232326).fade(0.96));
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

    /// Clean Apple Music sidebar: white `music` wordmark, embedded search, coral icons,
    /// Library links, and compact text-only Playlists list (no cover thumbnails or subtitles).
    fn apple_sidebar(&mut self, ui: &mut Ui, a: Rect) {
        let w = a.width();
        // Authentic white Apple Music double note + bold lowercase `music` wordmark
        ui.painter().icon(vec2(a.left() + 26., a.top() + 24.), 22., Icon::AppleMusicLogo, Color::WHITE);
        text(ui, sub(a, 40., 8., w - 82., 30.), "music", 20., Weight::Bold, Color::WHITE);
        if icon(ui, "apple-fold", sub(a, w - 36., 11., 24., 24.), Icon::Sidebar, tr("Collapse library"), false) {
            self.fold_library(true);
        }

        // Embedded dark rounded Search box
        ui.in_rect("apple-find", sub(a, 14., 46., w - 28., 32.), |ui| {
            let usual = std::mem::replace(&mut ui.ctx.theme.control_height, 32.);
            self.search_box(ui, w - 28., tr("Search"));
            ui.ctx.theme.control_height = usual;
        });

        let mut y = 88.;
        let top_nav: [(Icon, &str, Route, bool); 2] = [
            (Icon::Home, "Home", Route::home(), matches!(self.route, Route::Home(_))),
            (Icon::Sparkles, "New", Route::Releases, self.route == Route::Releases),
        ];
        for (idx, (ic, label, route, active)) in top_nav.into_iter().enumerate() {
            if self.apple_nav_row(ui, ("apple-top", idx), sub(a, 10., y, w - 20., 30.), ic, tr(label), active, APPLE_RED) {
                self.visit(route);
            }
            y += 31.;
        }

        y += 12.;
        text(ui, sub(a, 18., y, w - 32., 18.), tr("Library"), 11., Weight::Bold, Color::hex(0x8e8e93));
        y += 20.;

        let lib_active = self.route == Route::library();
        let lib_nav: [(Icon, &str, u8, bool); 5] = [
            (Icon::Clock, "Recently Added", 0, self.route == Route::Listening),
            (Icon::Mic, "Artists", 1, lib_active && self.v.kind == Some(2)),
            (Icon::Library, "Albums", 2, lib_active && self.v.kind == Some(1)),
            (Icon::Music, "Songs", 3, self.route.uri() == LIKED_SONGS_URI || self.route.uri() == LIKED),
            (Icon::Folder, "Local files", 4, self.route == Route::Files),
        ];
        for (ic, label, act, active) in lib_nav {
            if self.apple_nav_row(ui, ("apple-lib", act), sub(a, 10., y, w - 20., 29.), ic, tr(label), active, APPLE_RED) {
                match act {
                    0 => self.visit(Route::Listening),
                    1 => {
                        self.v.kind = Some(2);
                        self.visit(Route::library());
                    }
                    2 => {
                        self.v.kind = Some(1);
                        self.visit(Route::library());
                    }
                    3 => self.visit(Route::item(LIKED_SONGS_URI)),
                    _ => self.visit(Route::Files),
                }
            }
            y += 30.;
        }

        y += 12.;
        text(ui, sub(a, 18., y, w - 62., 18.), tr("Playlists"), 11., Weight::Bold, Color::hex(0x8e8e93));
        if icon(ui, "apple-create", sub(a, w - 38., y - 3., 24., 24.), Icon::Plus, tr("Create playlist"), false) {
            self.popup(ui.ctx, Menu::Create);
        }
        y += 22.;

        // "All Playlists" link matching Apple Music reference
        let all_pl_active = lib_active && self.v.kind == Some(0);
        if self.apple_nav_row(ui, "apple-all-pl", sub(a, 10., y, w - 20., 28.), Icon::List, tr("All Playlists"), all_pl_active, APPLE_RED) {
            self.v.kind = Some(0);
            self.visit(Route::library());
        }
        y += 30.;

        // Clean text-only scrollable playlists (ZERO cover thumbnails, ZERO subtitles!)
        let bottom = 50. + self.update_banner(ui, a);
        let list_area = Rect { min: vec2(a.left(), a.top() + y), max: vec2(a.right(), (a.bottom() - bottom).max(a.top() + y)) };
        self.apple_playlist_list(ui, list_area);

        // Footer: profile avatar + name left, Settings gear right
        ui.painter().fill(rect(a.left() + 14., a.bottom() - 48., w - 28., 1.), 0., Color::white(HAIRLINE));
        self.me(ui, sub(a, 14., a.height() - 39., 28., 28.));
        let name = match self.pages.get(&Route::Profile).map(AsRef::as_ref) {
            Some(Page::Profile(user)) => user.display_name.clone(),
            _ => String::new(),
        };
        if !name.is_empty() {
            text(ui, sub(a, 50., a.height() - 39., w - 98., 28.), &name, 13., Weight::Medium, Color::hex(0xe5e5ea));
        }
        if icon(
            ui,
            "apple-settings",
            sub(a, w - 42., a.height() - 40., 30., 30.),
            Icon::Gear,
            tr("Settings"),
            self.route == Route::Settings,
        ) {
            self.visit(Route::Settings);
        }
    }

    fn apple_nav_row(&self, ui: &mut Ui, key: impl Hash, item: Rect, ic: Icon, label: &str, active: bool, ic_color: Color) -> bool {
        let (r, h) = hit(ui, key, item, label);
        if active || h > 0.01 {
            ui.painter().fill(item, 7., Color::white(if active { 0.12 } else { 0.06 * h }));
        }
        ui.painter().icon(vec2(item.left() + 15., item.center().y), 15.5, ic, ic_color);
        let tint = if active { Color::WHITE } else { Color::hex(0xd8d8dc).lerp(Color::WHITE, h) };
        text(ui, sub(item, 32., 0., item.width() - 38., item.height()), label, 13., if active { Weight::Semibold } else { Weight::Regular }, tint);
        r.clicked()
    }

    /// Compact single-line text-only playlist rows matching Apple Music web/desktop.
    fn apple_playlist_list(&mut self, ui: &mut Ui, a: Rect) {
        let Some(items) = self.found(true) else {
            return;
        };
        let playlists: Vec<LibraryItem> = items
            .iter()
            .filter(|i| matches!(i.kind, LibraryKind::LikedSongs | LibraryKind::Playlist))
            .cloned()
            .collect();
        ui.in_rect("apple-pl-scroll", a, |ui| {
            ScrollArea::new()
                .id("apple-pl-list")
                .height(ui.available_height())
                .show(ui, |ui| {
                    ui.spacing = 0.;
                    for (idx, it) in playlists.iter().enumerate() {
                        let r_line = row(ui, 28.);
                        let item = sub(r_line, 10., 1., r_line.width() - 20., 26.);
                        let active = self.route.uri() == it.uri;
                        let title = item_title(&it.uri, &it.name);
                        let (r, h) = hit(ui, ("apple-pl", idx, &it.uri), item, title);
                        self.v.right_targets.push((item, Menu::library_item(it)));
                        if active || h > 0.01 {
                            ui.painter().fill(item, 7., Color::white(if active { 0.12 } else { 0.06 * h }));
                        }
                        let ic = if it.kind == LibraryKind::LikedSongs { Icon::Heart } else { Icon::Music };
                        let ic_tint = if it.kind == LibraryKind::LikedSongs || active { APPLE_RED } else { Color::hex(0x98989d) };
                        ui.painter().icon(vec2(item.left() + 15., item.center().y), 13.5, ic, ic_tint);
                        let txt_tint = if active { Color::WHITE } else { Color::hex(0xd4d4d8).lerp(Color::WHITE, h) };
                        text(ui, sub(item, 32., 0., item.width() - 36., item.height()), title, 12.5, if active { Weight::Semibold } else { Weight::Regular }, txt_tint);
                        if r.clicked() {
                            self.go(Route::item(&it.uri));
                        } else if r.secondary_clicked {
                            self.popup(ui.ctx, Menu::library_item(it));
                        }
                    }
                });
        });
    }

    fn apple_rail(&mut self, ui: &mut Ui, a: Rect) {
        let cx = a.width() * 0.5;
        ui.painter().icon(vec2(a.left() + cx, a.top() + 24.), 22., Icon::AppleMusicLogo, Color::WHITE);
        if icon(ui, "apple-unfold", sub(a, cx - 14., 46., 28., 28.), Icon::Sidebar, tr("Open library"), false) {
            self.fold_library(false);
        }
        if icon(ui, "apple-rail-home", sub(a, cx - 14., 84., 28., 28.), Icon::Home, tr("Home"), matches!(self.route, Route::Home(_))) {
            self.visit(Route::home());
        }
        if icon(ui, "apple-rail-new", sub(a, cx - 14., 118., 28., 28.), Icon::Sparkles, tr("New"), self.route == Route::Releases) {
            self.visit(Route::Releases);
        }
        if icon(ui, "apple-rail-lib", sub(a, cx - 14., 152., 28., 28.), Icon::Library, tr("Playlists"), self.route == Route::library()) {
            self.v.kind = Some(0);
            self.visit(Route::library());
        }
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

    /// Authentic Apple Music Home page:
    /// Big bold `Home` header, tall portrait `Top Picks for You` rounded cards,
    /// and clean square artwork shelves — zero Spotify filter pills, zero 2×4 grid.
    pub(crate) fn apple_music_home(&mut self, ui: &mut Ui, route: &Route, p: Option<&Page>) {
        ui.spacing = 0.;
        let title_r = row(ui, 44.);
        text(ui, title_r, tr("Home"), 34., Weight::Bold, Color::WHITE);
        ui.space(18.);

        let Some(Page::Home(h)) = p else {
            return self.pending(ui, route);
        };
        let sections = self.extra.home_sections(h);
        if sections.is_empty() {
            state(ui, Icon::Music, tr("Nothing here yet"), tr("Check back later"), None);
            return;
        }

        // Gather cards from non-grid shelves (or fallback to all cards) for the signature tall Top Picks row
        let mut pick_source: Vec<Card> = Vec::new();
        let mut regular_shelves: Vec<&HomeSection> = Vec::new();
        for (s, is_grid) in sections {
            if !is_grid && pick_source.is_empty() && s.cards.len() >= 3 {
                pick_source = s.cards.iter().take(5).cloned().collect();
            } else if !is_grid && !s.cards.is_empty() {
                regular_shelves.push(s);
            } else if is_grid && pick_source.len() < 5 {
                for c in s.cards.iter().take(5 - pick_source.len()) {
                    pick_source.push(c.clone());
                }
            }
        }
        // Always include favorite artists as a clean shelf if present
        let fav_artists = self.favorite_artists().to_vec();

        if !pick_source.is_empty() {
            let hdr = row(ui, 26.);
            text(ui, hdr, tr("Top Picks for You"), 18., Weight::Bold, Color::WHITE);
            ui.space(10.);
            let full_w = ui.available_width();
            let gap = 16.;
            let cols = if full_w >= 1120. { 5 } else if full_w >= 840. { 4 } else { 3 };
            let shown = pick_source.len().min(cols);
            let card_w = ((full_w - gap * (cols - 1) as f32) / cols as f32).max(160.);
            let card_h = (card_w * 1.32).min(360.);
            let strip = row(ui, card_h);
            for (idx, c) in pick_source.iter().take(shown).enumerate() {
                let b = sub(strip, idx as f32 * (card_w + gap), 0., card_w, card_h);
                self.apple_tall_card(ui, ("am-pick", idx, &c.uri), b, c);
            }
            ui.space(26.);
        }

        if !fav_artists.is_empty() {
            self.apple_home_shelf(ui, tr("Recently Played"), &fav_artists);
        }

        for s in regular_shelves {
            self.apple_home_shelf(ui, &s.title, &s.cards);
        }
    }

    fn apple_tall_card(&mut self, ui: &mut Ui, key: impl Hash, b: Rect, c: &Card) {
        let title = item_title(&c.uri, &c.title);
        let subtitle = strip_html(&c.subtitle);
        let (r, h) = hit(ui, key, b, title);
        self.v.right_targets.push((b, self.card_target(c)));
        let r_round = 12.;
        // Cover fills top portion / whole tall card cleanly with rounded corners
        self.cover(ui, b, &c.art, false, Icon::Music);
        // Smooth dark bottom scrim for crisp readable text
        let scrim = Rect { min: vec2(b.left(), b.top() + b.height() * 0.42), max: b.max };
        ui.painter().gradient(scrim, r_round, Color::black(0.), Color::black(0.84), vec2(0., 1.));
        ui.painter().stroke(b, r_round, 1., Color::white(if h > 0.01 { 0.22 } else { 0.08 }));
        // Subtle Apple Music mini badge top-right
        ui.painter().icon(vec2(b.right() - 18., b.top() + 18.), 14., Icon::AppleMusicLogo, Color::white(0.82));
        // Overlayed caption + bold title at bottom
        if !subtitle.is_empty() {
            text(ui, sub(b, 14., b.height() - 46., b.width() - 28., 16.), &subtitle, 11.5, Weight::Medium, Color::white(0.80));
        }
        text(ui, sub(b, 14., b.height() - 28., b.width() - 28., 22.), title, 14.5, Weight::Bold, Color::WHITE);
        if r.clicked() {
            self.choose(ui.ctx, c, false);
        } else if r.secondary_clicked {
            self.popup(ui.ctx, self.card_target(c));
        }
    }

    fn apple_home_shelf(&mut self, ui: &mut Ui, title: &str, cards: &[Card]) {
        if cards.is_empty() {
            return;
        }
        let hdr = row(ui, 26.);
        let tw = ui.ctx.measure(title, 18., Weight::Bold).x;
        let (hr, _) = hit(ui, ("am-hdr", title), sub(hdr, 0., 0., (tw + 26.).min(hdr.width()), 26.), title);
        text(ui, sub(hdr, 0., 0., tw + 4., 26.), title, 18., Weight::Bold, Color::WHITE);
        ui.painter().icon(vec2(hdr.left() + tw + 12., hdr.center().y + 1.), 13., Icon::ChevronRight, Color::hex(0x98989d));
        if hr.clicked() {
            self.open_cards_page(ui.ctx, title, None, cards);
        }
        ui.space(10.);

        let full_w = ui.available_width();
        let gap = 16.;
        let cols = if full_w >= 1120. { 6 } else if full_w >= 860. { 5 } else { 4 };
        let card_w = ((full_w - gap * (cols - 1) as f32) / cols as f32).clamp(140., 210.);
        let strip = row(ui, card_w + 46.);
        for (idx, c) in cards.iter().take(cols).enumerate() {
            let b = sub(strip, idx as f32 * (card_w + gap), 0., card_w, card_w + 44.);
            let art = sub(b, 0., 0., card_w, card_w);
            let title_s = item_title(&c.uri, &c.title);
            let sub_s = strip_html(&c.subtitle);
            let (r, h) = hit(ui, ("am-card", title, idx, &c.uri), b, title_s);
            self.v.right_targets.push((b, self.card_target(c)));
            self.cover(ui, art, &c.art, c.round, Icon::Music);
            if h > 0.01 {
                ui.painter().fill(art, if c.round { art.width() * 0.5 } else { 10. }, Color::white(0.08 * h));
            }
            text(ui, sub(b, 0., card_w + 7., card_w, 19.), title_s, 13., Weight::Medium, Color::WHITE);
            if !sub_s.is_empty() {
                text(ui, sub(b, 0., card_w + 25., card_w, 17.), &sub_s, 12., Weight::Regular, Color::hex(0x98989d));
            }
            if r.clicked() {
                self.choose(ui.ctx, c, false);
            } else if r.secondary_clicked {
                self.popup(ui.ctx, self.card_target(c));
            }
        }
        ui.space(22.);
    }

    /// Subtle floating nav chevrons (top-left) and compact Speed/FX + Devices trigger (top-right).
    fn apple_floating_nav(&mut self, ctx: &mut Context, main: Rect, shown: f32) {
        let nav_rect = rect(main.left() + 14., main.top() + 10., 64., 30.);
        let id_l = Id::new("apple-float-nav");
        let layer_l = ctx.layer(id_l, Order::Bar);
        let mut ui_l = Ui::new(ctx, layer_l, id_l, nav_rect);
        ui_l.opacity = shown;
        ui_l.painter().fill(nav_rect, Corner::Capsule, Color::black(0.28));
        ui_l.painter().stroke(nav_rect, Corner::Capsule, 1., Color::white(0.08));
        self.history_buttons(&mut ui_l, sub(nav_rect, 3., 0., 58., 30.));

        let util_rect = rect(main.right() - 80., main.top() + 10., 66., 30.);
        let id_r = Id::new("apple-float-util");
        let layer_r = ctx.layer(id_r, Order::Bar);
        let mut ui_r = Ui::new(ctx, layer_r, id_r, util_rect);
        ui_r.opacity = shown;
        ui_r.painter().fill(util_rect, Corner::Capsule, Color::black(0.28));
        ui_r.painter().stroke(util_rect, Corner::Capsule, 1., Color::white(0.08));
        self.pitch_bar_button(&mut ui_r, sub(util_rect, 3., 0., 30., 30.));
        if icon(&mut ui_r, "apple-devices", sub(util_rect, 33., 0., 30., 30.), Icon::Cast, tr("Devices"), self.v.pane == Pane::Connect) {
            self.flip(Pane::Connect);
        }
    }

    /// Floating Apple Music bottom capsule matching the web/desktop reference 1:1:
    /// Left transport cluster, center cover + title/artist-album + thin scrub bar,
    /// right ONLY Lyrics + Queue + Speaker (with clean popup volume slider).
    fn apple_bottom_pill(&mut self, ctx: &mut Context, a: Rect, shown: f32) {
        let mut vol_btn_rect = Rect::default();
        let vol_id = apple_vol_popup_id();
        Panel::new("apple-bottom-pill", a)
            .order(Order::Bar)
            .padding(0.)
            .corner(Corner::Capsule)
            .material(Material { tint: Some(PILL_BG.fade(0.94)), shadow: 0.36, ..Material::REGULAR })
            .show(ctx, |ui| {
                ui.opacity = shown;
                ui.painter().stroke(a, Corner::Capsule, 1., Color::white(0.14));
                self.player_wheel(ui, a);

                let w = a.width();
                let cy = a.center().y;
                let left_w = if w < 540. { 138. } else { 158. };
                let right_w = if w < 540. { 94. } else { 108. };

                // Left transport cluster (pure white Apple Music glyphs, zero heavy play circle)
                let st = self.audio.clone();
                let repeat_ic = match st.repeat {
                    RepeatMode::Track => Icon::RepeatOne,
                    _ => Icon::Repeat,
                };
                let step = if w < 540. { 25. } else { 28. };
                let lx = a.left() + 18.;
                let controls: [(Icon, &str, bool, f32); 5] = [
                    (Icon::Shuffle, tr("Shuffle"), st.shuffle, 14.5),
                    (Icon::SkipBack, tr("Previous"), false, 15.5),
                    (if st.is_playing() { Icon::Pause } else { Icon::Play }, if st.is_playing() { tr("Pause") } else { tr("Play") }, false, 18.5),
                    (Icon::SkipForward, tr("Next"), false, 15.5),
                    (repeat_ic, tr("Repeat"), st.repeat != RepeatMode::Off, 14.5),
                ];
                for (i, (ic, tip, active, sz)) in controls.into_iter().enumerate() {
                    let br = Rect::from_center_size(vec2(lx + i as f32 * step + 12., cy), Vec2::splat(26.));
                    let (r, hv) = hit(ui, ("apple-ctl", i), br, tip);
                    if hv > 0.01 {
                        ui.painter().fill(br, Corner::Capsule, Color::white(0.08 * hv));
                    }
                    let tint = if active { APPLE_RED } else { Color::hex(0xe5e5ea).lerp(Color::WHITE, hv) };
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

                // Center track box + bottom thin scrub line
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
                        text(ui, rect(t_rect.left(), t_rect.top(), tw + 2., 18.), title, 12.5, Weight::Semibold, Color::WHITE);
                        explicit_badge(ui, rect(t_rect.left() + tw + 4., t_rect.top() + 1., 14., 16.));
                    } else {
                        text(ui, t_rect, title, 12.5, Weight::Semibold, Color::WHITE);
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

                // Right cluster: ONLY Lyrics, Queue, Speaker (clean 1:1 Apple Music reference)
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
            });

        // Clean floating volume popup directly above speaker icon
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
                .material(Material { tint: Some(Color::hex(0x2c2c30).fade(0.96)), shadow: 0.25, ..Material::REGULAR })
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
