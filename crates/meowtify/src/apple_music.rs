//! Custom 1:1 Apple Music web/desktop layout built completely independently from Spotify/Glass.
//! Covers sidebar, floating bottom playback capsule, Home, Recently Added grid, All Playlists,
//! New/Featured, Songs table, Playlist detail, and Album detail.
use super::*;
use crate::changes::Change;
use crate::library::item_line;
use crate::pages::is_liked;
use menus::Menu;
use rust_glass::geometry::lerp;
use shell::{PAGE_MIN, RAIL, SLIDE};
use std::hash::Hash;

const SIDE_W: f32 = 264.;
const PILL_H: f32 = 54.;
const PILL_BOTTOM: f32 = 16.;
const HAIRLINE: f32 = 0.08;
const APPLE_ACCENT: Color = Color::hex(0x58c3ee);
const STAR_RED: Color = Color::hex(0xfa2d48);
const APPLE_GOLD: Color = Color::hex(0xf5c542);
const CANVAS_BG: Color = Color::hex(0x1f1f1f);
const SIDE_BG: Color = Color::hex(0x232325);
const PILL_BG: Color = Color::hex(0x242427);
const ROW_ALT: Color = Color::hex(0x242426);
const ROW_ACTIVE: Color = Color::hex(0x313135);
const TEXT_MUTED: Color = Color::hex(0x98989d);

fn apple_vol_popup_id() -> Id {
    Id::new("apple-vol-popup")
}

/// Draws Apple Music's iconic white rounded-square cover with bold red 5-point star for Favorites.
fn draw_favorites_art(ui: &mut Ui, a: Rect, radius: f32) {
    let mut p = ui.painter();
    p.fill(a, radius, Color::hex(0xebebee));
    let sz = a.width().min(a.height()) * 0.50;
    p.icon(a.center(), sz, Icon::Star, STAR_RED);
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

        let pill_w = (main.width() - 80.).clamp(480., 660.).min((main.width() - 24.).max(320.));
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
            match song.as_ref().filter(|_| lyrics_mode) {
                Some(song) => self.lyrics_page(ctx, Rect { min: main.min + vec2(0., 44.), max: vec2(main.max.x, pill_rect.top() - 10.) }, song, 1. - expand),
                None => self.content(ctx, main, (1. - expand * 2.).max(0.), (42., 94.), (0., 42.), 1., 0.),
            }
            self.v.page_targets = self.v.right_targets.len();

            // Subtle floating nav chevrons + Speed/FX + Devices
            self.apple_floating_nav(ctx, main, 1. - expand);

            // Matte #252528 left sidebar (exact Apple Music web/desktop match)
            let sb_fill = if self.extra.apple_artwork_tint {
                Color::hex(0x202023).fade(0.76)
            } else {
                SIDE_BG.fade(0.99)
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

            // Floating bottom playback capsule (exact Apple Music web/desktop match)
            self.apple_bottom_pill(ctx, pill_rect, 1. - expand);
        } else {
            self.dj_button(rect(-99., -99., 32., 32.));
        }

        if expand > 0.001 {
            let color = self.cover_color(song.as_ref().map(|t| (&t.art, t.color)));
            let top = color.lerp(CANVAS_BG, if self.extra.apple_artwork_tint { 0.25 } else { 0.45 }).fade(expand);
            ctx.background().gradient(s, 0., top, Color::hex(0x111113).fade(expand), vec2(0.15, 1.));
            let right = if pane_mode { side.left() } else { s.right() };
            self.stage(ctx, Rect { min: vec2(26., strip + 16.), max: vec2(right - 26., s.bottom() - 16.) }, expand);
        }

        if pane > 0.001 {
            let p_id = Id::new("apple-inspector");
            let p_layer = ctx.layer(p_id, Order::Bar);
            let mut p_ui = Ui::new(ctx, p_layer, p_id, side);
            p_ui.clip = side;
            p_ui.painter().fill(side, 0., Color::hex(0x232326).fade(0.97));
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

    /// Dispatches custom 1:1 Apple Music views so nothing from Spotify/Glass leaks in.
    pub(crate) fn apple_music_page(&mut self, ui: &mut Ui, route: &Route, p: Option<&Page>) -> bool {
        match (route, p) {
            (Route::Home(_), _) => {
                self.apple_music_home(ui, route, p);
                true
            }
            (Route::Listening, _) => {
                self.apple_recently_added_page(ui);
                true
            }
            (Route::Releases, Some(Page::Cards(c))) => {
                self.apple_new_page(ui, c);
                true
            }
            (Route::Library(_), Some(Page::Library(_))) => {
                self.apple_library_page(ui, route);
                true
            }
            (_, Some(Page::List(l))) => {
                if is_liked(&l.uri) {
                    self.apple_songs_page(ui, l);
                } else {
                    self.apple_playlist_page(ui, l);
                }
                true
            }
            (_, Some(Page::Album(a))) => {
                self.apple_album_page(ui, a);
                true
            }
            _ => false,
        }
    }

    fn apple_sidebar(&mut self, ui: &mut Ui, a: Rect) {
        let w = a.width();
        // Generous top Apple Music logo matching the web/desktop reference
        ui.painter().icon(vec2(a.left() + 30., a.top() + 32.), 23., Icon::AppleMusicLogo, Color::WHITE);
        text(ui, sub(a, 46., 15., w - 92., 34.), "music", 21., Weight::Bold, Color::WHITE);
        if icon(ui, "apple-fold", sub(a, w - 38., 20., 24., 24.), Icon::Sidebar, tr("Collapse library"), false) {
            self.fold_library(true);
        }

        // Clean nav items with sky-blue #58C3EE icons (Search opens search bar inline or page)
        let mut y = 66.;
        let search_open = matches!(self.route, Route::Search(_)) || self.v.focus_search;
        if search_open {
            ui.in_rect("apple-find", sub(a, 16., y, w - 32., 32.), |ui| {
                let usual = std::mem::replace(&mut ui.ctx.theme.control_height, 32.);
                self.search_box(ui, w - 32., tr("Search"));
                ui.ctx.theme.control_height = usual;
            });
            y += 40.;
        } else {
            if self.apple_nav_row(ui, "apple-search-btn", sub(a, 12., y, w - 24., 34.), Icon::Search, tr("Search"), false, APPLE_ACCENT) {
                self.v.focus_search = true;
                self.visit(Route::Search(String::new()));
            }
            y += 35.;
        }

        let top_nav: [(Icon, &str, Route, bool); 2] = [
            (Icon::Home, "Home", Route::home(), matches!(self.route, Route::Home(_))),
            (Icon::Sparkles, "New", Route::Releases, self.route == Route::Releases),
        ];
        for (idx, (ic, label, route, active)) in top_nav.into_iter().enumerate() {
            if self.apple_nav_row(ui, ("apple-top", idx), sub(a, 12., y, w - 24., 34.), ic, tr(label), active, APPLE_ACCENT) {
                self.visit(route);
            }
            y += 35.;
        }

        y += 18.;
        text(ui, sub(a, 24., y, w - 40., 18.), tr("Library"), 11.5, Weight::Bold, Color::hex(0x8e8e93));
        y += 22.;

        let lib_active = self.route == Route::library();
        let lib_nav: [(Icon, &str, u8, bool); 5] = [
            (Icon::Clock, "Recently Added", 0, self.route == Route::Listening),
            (Icon::Mic, "Artists", 1, lib_active && self.v.kind == Some(2)),
            (Icon::Library, "Albums", 2, lib_active && self.v.kind == Some(1)),
            (Icon::Music, "Songs", 3, self.route.uri() == LIKED_SONGS_URI || self.route.uri() == LIKED),
            (Icon::Folder, "Local files", 4, self.route == Route::Files),
        ];
        for (ic, label, act, active) in lib_nav {
            if self.apple_nav_row(ui, ("apple-lib", act), sub(a, 12., y, w - 24., 33.), ic, tr(label), active, APPLE_ACCENT) {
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
            y += 34.;
        }

        y += 18.;
        text(ui, sub(a, 24., y, w - 68., 18.), tr("Playlists"), 11.5, Weight::Bold, Color::hex(0x8e8e93));
        if icon(ui, "apple-create", sub(a, w - 40., y - 3., 24., 24.), Icon::Plus, tr("Create playlist"), false) {
            self.popup(ui.ctx, Menu::Create);
        }
        y += 24.;

        let all_pl_active = lib_active && self.v.kind == Some(0);
        if self.apple_nav_row(ui, "apple-all-pl", sub(a, 12., y, w - 24., 32.), Icon::List, tr("All Playlists"), all_pl_active, APPLE_ACCENT) {
            self.v.kind = Some(0);
            self.visit(Route::library());
        }
        y += 34.;

        let bottom = 54. + self.update_banner(ui, a);
        let list_area = Rect { min: vec2(a.left(), a.top() + y), max: vec2(a.right(), (a.bottom() - bottom).max(a.top() + y)) };
        self.apple_playlist_list(ui, list_area);

        ui.painter().fill(rect(a.left() + 18., a.bottom() - 52., w - 36., 1.), 0., Color::white(HAIRLINE));
        self.me(ui, sub(a, 18., a.height() - 41., 28., 28.));
        let name = match self.pages.get(&Route::Profile).map(AsRef::as_ref) {
            Some(Page::Profile(user)) => user.display_name.clone(),
            _ => String::new(),
        };
        if !name.is_empty() {
            text(ui, sub(a, 56., a.height() - 41., w - 104., 28.), &name, 13.5, Weight::Medium, Color::hex(0xe5e5ea));
        }
        if icon(ui, "apple-settings", sub(a, w - 44., a.height() - 42., 30., 30.), Icon::Gear, tr("Settings"), self.route == Route::Settings) {
            self.visit(Route::Settings);
        }
    }

    fn apple_nav_row(&self, ui: &mut Ui, key: impl Hash, item: Rect, ic: Icon, label: &str, active: bool, ic_color: Color) -> bool {
        let (r, h) = hit(ui, key, item, label);
        if active || h > 0.01 {
            ui.painter().fill(item, 8., Color::white(if active { 0.12 } else { 0.06 * h }));
        }
        ui.painter().icon(vec2(item.left() + 19., item.center().y), 16.5, ic, ic_color);
        let tint = if active { Color::WHITE } else { Color::hex(0xdcdddf).lerp(Color::WHITE, h) };
        text(ui, sub(item, 40., 0., item.width() - 48., item.height()), label, 14., if active { Weight::Semibold } else { Weight::Regular }, tint);
        r.clicked()
    }

    fn apple_playlist_list(&mut self, ui: &mut Ui, a: Rect) {
        let Some(items) = self.found(true) else { return };
        let playlists: Vec<LibraryItem> = items
            .iter()
            .filter(|i| matches!(i.kind, LibraryKind::LikedSongs | LibraryKind::Playlist))
            .cloned()
            .collect();
        ui.in_rect("apple-pl-scroll", a, |ui| {
            ScrollArea::new().id("apple-pl-list").height(ui.available_height()).show(ui, |ui| {
                ui.spacing = 0.;
                for (idx, it) in playlists.iter().enumerate() {
                    let r_line = row(ui, 32.);
                    let item = sub(r_line, 12., 1., r_line.width() - 24., 30.);
                    let active = self.route.uri() == it.uri;
                    let title = item_title(&it.uri, &it.name);
                    let (r, h) = hit(ui, ("apple-pl", idx, &it.uri), item, title);
                    self.v.right_targets.push((item, Menu::library_item(it)));
                    if active || h > 0.01 {
                        ui.painter().fill(item, 8., Color::white(if active { 0.12 } else { 0.06 * h }));
                    }
                    let ic = if it.kind == LibraryKind::LikedSongs { Icon::Star } else { Icon::Music };
                    ui.painter().icon(vec2(item.left() + 19., item.center().y), 14.5, ic, APPLE_ACCENT);
                    let txt_tint = if active { Color::WHITE } else { Color::hex(0xd4d4d8).lerp(Color::WHITE, h) };
                    text(ui, sub(item, 40., 0., item.width() - 48., item.height()), title, 13.5, if active { Weight::Semibold } else { Weight::Regular }, txt_tint);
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
        if icon(ui, "apple-rail-settings", sub(a, cx - 15., a.height() - 40., 30., 30.), Icon::Gear, tr("Settings"), self.route == Route::Settings) {
            self.visit(Route::Settings);
        }
    }

    // -------------------------------------------------------------------------
    // Screenshot 2: Home ("Inicio" / "Top Picks for You" tall portrait cards + square shelves)
    // -------------------------------------------------------------------------
    pub(crate) fn apple_music_home(&mut self, ui: &mut Ui, route: &Route, p: Option<&Page>) {
        ui.spacing = 0.;
        ui.space(22.);
        let title_r = row(ui, 42.);
        text(ui, title_r, tr("Home"), 32., Weight::Bold, Color::WHITE);
        ui.space(18.);

        let Some(Page::Home(h)) = p else {
            return self.pending(ui, route);
        };
        let sections = self.extra.home_sections(h);
        if sections.is_empty() {
            state(ui, Icon::Music, tr("Nothing here yet"), tr("Check back later"), None);
            return;
        }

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
        let fav_artists = self.favorite_artists().to_vec();

        if !pick_source.is_empty() {
            let hdr = row(ui, 24.);
            text(ui, hdr, tr("Top Picks for You"), 17., Weight::Bold, Color::WHITE);
            ui.space(10.);
            let full_w = ui.available_width();
            let gap = 16.;
            let cols = if full_w >= 1100. { 5 } else if full_w >= 820. { 4 } else { 3 };
            let card_w = ((full_w - gap * (cols - 1) as f32) / cols as f32).max(150.);
            let card_h = (card_w * 1.32).min(340.);
            let strip = row(ui, card_h);
            for (idx, c) in pick_source.iter().take(cols).enumerate() {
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
        let rr = 12.;
        if is_liked(&c.uri) {
            ui.painter().fill(b, rr, Color::hex(0x96969b));
            let inset_z = (b.width() - 28.).max(60.);
            draw_favorites_art(ui, sub(b, 14., 16., inset_z, inset_z), 10.);
            text(ui, sub(b, 14., b.height() - 50., b.width() - 28., 16.), tr("Made for You"), 11., Weight::Medium, Color::white(0.88));
            text(ui, sub(b, 14., b.height() - 32., b.width() - 28., 22.), title, 14.5, Weight::Bold, Color::WHITE);
        } else {
            self.cover(ui, b, &c.art, false, Icon::Music);
            let top_scrim = Rect { min: b.min, max: vec2(b.right(), b.top() + 54.) };
            ui.painter().gradient(top_scrim, rr, Color::black(0.36), Color::black(0.), vec2(0., 1.));
            let scrim = Rect { min: vec2(b.left(), b.top() + b.height() * 0.44), max: b.max };
            ui.painter().gradient(scrim, rr, Color::black(0.), Color::black(0.86), vec2(0., 1.));
            ui.painter().icon(vec2(b.right() - 20., b.top() + 18.), 14., Icon::AppleMusicLogo, Color::white(0.92));
            if !subtitle.is_empty() {
                text(ui, sub(b, 14., b.height() - 48., b.width() - 28., 16.), &subtitle, 11., Weight::Medium, Color::white(0.80));
            }
            text(ui, sub(b, 14., b.height() - 30., b.width() - 28., 22.), title, 14.5, Weight::Bold, Color::WHITE);
        }
        if h > 0.01 {
            ui.painter().stroke(b, rr, 1., Color::white(0.22 * h));
        }
        if r.clicked() {
            self.choose(ui.ctx, c, false);
        } else if r.secondary_clicked {
            self.popup(ui.ctx, self.card_target(c));
        }
    }

    fn apple_home_shelf(&mut self, ui: &mut Ui, title: &str, cards: &[Card]) {
        if cards.is_empty() { return; }
        let hdr = row(ui, 24.);
        let tw = ui.ctx.measure(title, 17., Weight::Bold).x;
        let (hr, _) = hit(ui, ("am-hdr", title), sub(hdr, 0., 0., (tw + 26.).min(hdr.width()), 24.), title);
        text(ui, sub(hdr, 0., 0., tw + 4., 24.), title, 17., Weight::Bold, Color::WHITE);
        ui.painter().icon(vec2(hdr.left() + tw + 12., hdr.center().y + 1.), 13., Icon::ChevronRight, TEXT_MUTED);
        if hr.clicked() {
            self.open_cards_page(ui.ctx, title, None, cards);
        }
        ui.space(10.);

        let full_w = ui.available_width();
        let gap = 16.;
        let cols = if full_w >= 1100. { 6 } else if full_w >= 860. { 5 } else { 4 };
        let card_w = ((full_w - gap * (cols - 1) as f32) / cols as f32).clamp(138., 210.);
        let strip = row(ui, card_w + 46.);
        for (idx, c) in cards.iter().take(cols).enumerate() {
            let b = sub(strip, idx as f32 * (card_w + gap), 0., card_w, card_w + 44.);
            self.apple_square_card(ui, ("am-card", title, idx, &c.uri), b, card_w, c);
        }
        ui.space(22.);
    }

    fn apple_square_card(&mut self, ui: &mut Ui, key: impl Hash, b: Rect, z: f32, c: &Card) {
        let art = sub(b, 0., 0., z, z);
        let title_s = item_title(&c.uri, &c.title);
        let sub_s = strip_html(&c.subtitle);
        let (r, h) = hit(ui, key, b, title_s);
        self.v.right_targets.push((b, self.card_target(c)));
        if is_liked(&c.uri) {
            draw_favorites_art(ui, art, 8.);
        } else {
            self.cover(ui, art, &c.art, c.round, Icon::Music);
        }
        if h > 0.01 {
            ui.painter().fill(art, if c.round { z * 0.5 } else { 8. }, Color::white(0.08 * h));
        }
        text(ui, sub(b, 0., z + 7., z, 18.), title_s, 12.5, Weight::Medium, Color::WHITE);
        if !sub_s.is_empty() {
            text(ui, sub(b, 0., z + 24., z, 16.), &sub_s, 11.5, Weight::Regular, TEXT_MUTED);
        }
        if r.clicked() {
            self.choose(ui.ctx, c, false);
        } else if r.secondary_clicked {
            self.popup(ui.ctx, self.card_target(c));
        }
    }

    // -------------------------------------------------------------------------
    // Screenshot 1: Recently Added (6-column pure album/track cover grid)
    // -------------------------------------------------------------------------
    fn apple_recently_added_page(&mut self, ui: &mut Ui) {
        ui.spacing = 0.;
        ui.space(22.);
        let hdr = row(ui, 36.);
        text(ui, hdr, tr("Recently Added"), 24., Weight::Bold, Color::WHITE);
        ui.space(14.);
        let played: Vec<RecentItem> = self.extra.played.clone();
        if played.is_empty() {
            state(ui, Icon::Clock, tr("Nothing recently added"), tr("Play songs or albums to see them here"), None);
            return;
        }
        let mut seen = HashSet::new();
        let mut cards = Vec::new();
        for item in &played {
            if seen.insert(item.uri.clone()) {
                cards.push(Card {
                    uri: item.uri.clone(),
                    kind: item.kind,
                    title: item.title.clone(),
                    subtitle: item.subtitle.clone(),
                    art: item.art.clone(),
                    color: item.color,
                    round: false,
                    track: None,
                });
            }
        }
        let full_w = ui.available_width();
        let gap = 16.;
        let cols = if full_w >= 1120. { 6 } else if full_w >= 880. { 5 } else { 4 };
        let z = ((full_w - gap * (cols - 1) as f32) / cols as f32).max(120.);
        for (idx, b) in cells(ui, cards.len(), cols, vec2(gap, 20.), z + 44.) {
            self.apple_square_card(ui, ("am-recent", idx, &cards[idx].uri), b, z, &cards[idx]);
        }
    }

    // -------------------------------------------------------------------------
    // Screenshot 4: All Playlists / Albums / Artists clean grid
    // -------------------------------------------------------------------------
    fn apple_library_page(&mut self, ui: &mut Ui, route: &Route) {
        ui.spacing = 0.;
        ui.space(22.);
        let root = route.uri().is_empty();
        let heading = match (root, self.v.kind) {
            (true, Some(0)) => tr("All Playlists"),
            (true, Some(1)) => tr("Albums"),
            (true, Some(2)) => tr("Artists"),
            _ => tr("Library"),
        };
        let hdr = row(ui, 36.);
        text(ui, hdr, heading, 24., Weight::Bold, Color::WHITE);
        ui.space(14.);

        let items = if root { self.found(false) } else { self.sorted(2, route, None, None, false, String::new()) }.unwrap_or_default();
        if items.is_empty() {
            state(ui, Icon::Library, tr("Nothing here yet"), tr("Add items to your library to see them here"), None);
            return;
        }
        let full_w = ui.available_width();
        let gap = 18.;
        let cols = if full_w >= 1120. { 6 } else if full_w >= 880. { 5 } else { 4 };
        let z = ((full_w - gap * (cols - 1) as f32) / cols as f32).max(130.);
        for (idx, b) in cells(ui, items.len(), cols, vec2(gap, 22.), z + 44.) {
            let it = &items[idx];
            let art = sub(b, 0., 0., z, z);
            let title = item_title(&it.uri, &it.name);
            let round = it.kind == LibraryKind::Artist;
            let (r, h) = hit(ui, ("am-lib-card", idx, &it.uri), b, title);
            self.v.right_targets.push((b, Menu::library_item(it)));
            if it.kind == LibraryKind::LikedSongs {
                draw_favorites_art(ui, art, 8.);
            } else if it.kind == LibraryKind::Folder {
                folder_art(ui, art);
            } else {
                self.cover(ui, art, &it.art, round, Icon::Music);
            }
            if h > 0.01 {
                ui.painter().fill(art, if round { z * 0.5 } else { 8. }, Color::white(0.08 * h));
            }
            text(ui, sub(b, 0., z + 7., z, 18.), title, 12.5, Weight::Medium, Color::WHITE);
            text(ui, sub(b, 0., z + 24., z, 16.), &item_line(it), 11.5, Weight::Regular, TEXT_MUTED);
            if r.clicked() {
                if it.kind == LibraryKind::Folder {
                    self.go(Route::Library(it.uri.clone()));
                } else {
                    self.go(Route::item(&it.uri));
                }
            } else if r.secondary_clicked {
                self.popup(ui.ctx, Menu::library_item(it));
            }
        }
    }

    // -------------------------------------------------------------------------
    // Screenshot 6: New / Featured releases
    // -------------------------------------------------------------------------
    fn apple_new_page(&mut self, ui: &mut Ui, p: &CardPage) {
        self.releases_seen();
        ui.spacing = 0.;
        ui.space(22.);
        let hdr = row(ui, 42.);
        text(ui, hdr, tr("New"), 32., Weight::Bold, Color::WHITE);
        ui.space(14.);
        let sub_hdr = row(ui, 24.);
        text(ui, sub_hdr, tr("Latest Releases"), 17., Weight::Bold, Color::WHITE);
        ui.space(10.);
        let full_w = ui.available_width();
        let gap = 16.;
        let cols = if full_w >= 1120. { 6 } else if full_w >= 880. { 5 } else { 4 };
        let z = ((full_w - gap * (cols - 1) as f32) / cols as f32).max(130.);
        for (idx, b) in cells(ui, p.cards.len(), cols, vec2(gap, 20.), z + 44.) {
            self.apple_square_card(ui, ("am-new", idx, &p.cards[idx].uri), b, z, &p.cards[idx]);
        }
    }

    // -------------------------------------------------------------------------
    // Screenshot 3: Playlist Detail (1:1 header + circular Shuffle + white Play pill + 4-col table)
    // -------------------------------------------------------------------------
    fn apple_playlist_page(&mut self, ui: &mut Ui, l: &PlaylistPage) {
        ui.spacing = 0.;
        ui.space(24.);
        let w = ui.available_width();
        let cover_z = if w < 700. { 164. } else { 216. };
        let header = row(ui, cover_z);
        let cov = sub(header, 0., 0., cover_z, cover_z);
        ui.painter().shadow(cov, 10., 22., Color::black(0.45));
        if is_liked(&l.uri) {
            draw_favorites_art(ui, cov, 10.);
        } else {
            self.cover(ui, cov, &l.art, false, Icon::Music);
        }

        let tx = cover_z + 28.;
        let tw = (w - tx - 44.).max(120.);
        let title = item_title(&l.uri, &l.title);
        let ty = header.top() + cover_z * 0.42 - 14.;
        let title_r = rect(header.left() + tx, ty, tw, 36.);
        text(ui, title_r, title, 28., Weight::Bold, Color::WHITE);
        let t_meas = ui.ctx.measure(title, 28., Weight::Bold).x.min(tw - 20.);
        ui.painter().fill(Rect::from_center_size(vec2(title_r.left() + t_meas + 14., title_r.center().y), Vec2::splat(7.)), Corner::Capsule, APPLE_GOLD);
        if !l.owner.is_empty() {
            text(ui, rect(header.left() + tx, ty + 34., tw, 20.), &l.owner, 14., Weight::Medium, APPLE_ACCENT);
        }

        // Action row directly at bottom of header cover: [Shuffle circle] [Play white pill] [Save/Check circle]
        let (label, context) = self.likes_context(&l.title, &l.uri);
        let on = self.audio.is_context_active(&context);
        let ay = header.bottom() - 42.;
        let mut ax = header.left() + tx;
        if l.tracks.len() > 1 {
            let sr = rect(ax, ay, 36., 36.);
            let (shr, shh) = hit(ui, "am-pl-shuffle", sr, tr("Shuffle"));
            ui.painter().fill(sr, Corner::Capsule, Color::hex(if on && self.audio.shuffle { 0x47474b } else { 0x333336 }).lerp(Color::hex(0x4c4c50), shh));
            ui.painter().icon(sr.center(), 15., Icon::Shuffle, if on && self.audio.shuffle { APPLE_ACCENT } else { Color::WHITE });
            if shr.clicked() {
                if on {
                    self.toggle_shuffle_active();
                } else {
                    self.start_collection(&label, &context, &l.tracks, Some(ui.ctx.frame as usize % l.tracks.len()));
                }
            }
            ax += 46.;
        }
        let play_lbl = if on && self.audio.is_playing() { tr("Pause") } else { tr("Play") };
        let pw = (ui.ctx.measure(play_lbl, 13.5, Weight::Bold).x + 50.).clamp(108., 154.);
        let pr_rect = rect(ax, ay, pw, 36.);
        let (pr, ph) = hit(ui, "am-pl-play", pr_rect, play_lbl);
        ui.painter().fill(pr_rect, Corner::Capsule, Color::hex(0xf2f2f7).lerp(Color::WHITE, ph * 0.4));
        ui.painter().icon(vec2(pr_rect.left() + 24., pr_rect.center().y), 14., if on && self.audio.is_playing() { Icon::Pause } else { Icon::Play }, Color::hex(0x111113));
        text(ui, sub(pr_rect, 38., 0., pw - 44., 36.), play_lbl, 13.5, Weight::Bold, Color::hex(0x111113));
        if pr.clicked() {
            if on { self.toggle() } else { self.start_collection(&label, &context, &l.tracks, None) }
        }
        ax += pw + 10.;

        let saved = self.saved(&l.uri);
        let ck = rect(ax, ay, 36., 36.);
        let (ckr, ckh) = hit(ui, "am-pl-save", ck, if saved { tr("Saved") } else { tr("Save") });
        ui.painter().fill(ck, Corner::Capsule, Color::hex(0x333336).lerp(Color::hex(0x4a4a4e), ckh));
        ui.painter().icon(ck.center(), 15., if saved { Icon::Check } else { Icon::Plus }, Color::WHITE);
        if ckr.clicked() {
            let item = LibraryItem { name: l.title.clone(), uri: l.uri.clone(), kind: LibraryKind::Playlist, art: l.art.clone(), ..Default::default() };
            self.change(ui.ctx, Change::Save(item, !saved));
        }

        // Top-right circular More menu button matching Screenshot 3
        let mr = rect(header.right() - 34., header.top(), 34., 34.);
        let (mres, mh) = hit(ui, "am-pl-more", mr, tr("More options"));
        ui.painter().fill(mr, Corner::Capsule, Color::hex(0x2c2c30).lerp(Color::hex(0x3e3e42), mh));
        ui.painter().icon(mr.center(), 15., Icon::Ellipsis, Color::WHITE);
        let own = !is_liked(&l.uri) && l.owner == "You";
        if mres.clicked() {
            self.popup(ui.ctx, Menu::Details(l.uri.clone(), l.title.clone(), own));
        }

        ui.space(26.);
        self.apple_track_table(ui, &label, &context, &l.tracks, true, false);
    }

    // -------------------------------------------------------------------------
    // Album Detail (clean Apple Music album header + numbered rows)
    // -------------------------------------------------------------------------
    fn apple_album_page(&mut self, ui: &mut Ui, a: &AlbumPage) {
        ui.spacing = 0.;
        ui.space(24.);
        let w = ui.available_width();
        let cover_z = if w < 700. { 164. } else { 216. };
        let header = row(ui, cover_z);
        let cov = sub(header, 0., 0., cover_z, cover_z);
        ui.painter().shadow(cov, 10., 22., Color::black(0.45));
        self.cover(ui, cov, &a.art, false, Icon::Music);

        let tx = cover_z + 28.;
        let tw = (w - tx - 44.).max(120.);
        let ty = header.top() + cover_z * 0.36;
        text(ui, rect(header.left() + tx, ty, tw, 36.), &a.title, 28., Weight::Bold, Color::WHITE);
        if !a.artist_names.is_empty() {
            text(ui, rect(header.left() + tx, ty + 34., tw, 22.), &a.artist_names, 18., Weight::Medium, APPLE_ACCENT);
        }
        let meta = if a.year.is_empty() { a.album_type.clone() } else { format!("{} · {}", a.album_type, a.year) };
        text(ui, rect(header.left() + tx, ty + 58., tw, 18.), &meta, 12., Weight::Semibold, TEXT_MUTED);

        let on = self.audio.is_context_active(&a.uri);
        let ay = header.bottom() - 42.;
        let mut ax = header.left() + tx;
        let play_lbl = if on && self.audio.is_playing() { tr("Pause") } else { tr("Play") };
        let pw = (ui.ctx.measure(play_lbl, 13.5, Weight::Bold).x + 50.).clamp(108., 154.);
        let pr_rect = rect(ax, ay, pw, 36.);
        let (pr, ph) = hit(ui, "am-alb-play", pr_rect, play_lbl);
        ui.painter().fill(pr_rect, Corner::Capsule, Color::hex(0xf2f2f7).lerp(Color::WHITE, ph * 0.4));
        ui.painter().icon(vec2(pr_rect.left() + 24., pr_rect.center().y), 14., if on && self.audio.is_playing() { Icon::Pause } else { Icon::Play }, Color::hex(0x111113));
        text(ui, sub(pr_rect, 38., 0., pw - 44., 36.), play_lbl, 13.5, Weight::Bold, Color::hex(0x111113));
        if pr.clicked() {
            if on { self.toggle() } else { self.start_collection(&a.title, &a.uri, &a.tracks, None) }
        }
        ax += pw + 10.;
        if a.tracks.len() > 1 {
            let sr = rect(ax, ay, 36., 36.);
            let (shr, shh) = hit(ui, "am-alb-shuffle", sr, tr("Shuffle"));
            ui.painter().fill(sr, Corner::Capsule, Color::hex(0x333336).lerp(Color::hex(0x4c4c50), shh));
            ui.painter().icon(sr.center(), 15., Icon::Shuffle, if on && self.audio.shuffle { APPLE_ACCENT } else { Color::WHITE });
            if shr.clicked() {
                if on { self.toggle_shuffle_active() } else { self.start_collection(&a.title, &a.uri, &a.tracks, Some(ui.ctx.frame as usize % a.tracks.len())) }
            }
            ax += 46.;
        }
        let saved = self.saved(&a.uri);
        let ck = rect(ax, ay, 36., 36.);
        let (ckr, ckh) = hit(ui, "am-alb-save", ck, if saved { tr("Saved") } else { tr("Save") });
        ui.painter().fill(ck, Corner::Capsule, Color::hex(0x333336).lerp(Color::hex(0x4a4a4e), ckh));
        ui.painter().icon(ck.center(), 15., if saved { Icon::Check } else { Icon::Plus }, Color::WHITE);
        if ckr.clicked() {
            let item = LibraryItem { name: a.title.clone(), uri: a.uri.clone(), kind: LibraryKind::Album, art: a.art.clone(), ..Default::default() };
            self.change(ui.ctx, Change::Save(item, !saved));
        }

        ui.space(26.);
        self.apple_track_table(ui, &a.title, &a.uri, &a.tracks, false, true);
    }

    // -------------------------------------------------------------------------
    // Screenshot 5: Full-width Songs table ("Canciones" centered header + alternating rows)
    // -------------------------------------------------------------------------
    fn apple_songs_page(&mut self, ui: &mut Ui, l: &PlaylistPage) {
        ui.spacing = 0.;
        ui.space(18.);
        let hdr = row(ui, 30.);
        center(ui, hdr, tr("Songs"), 16., Weight::Bold, Color::WHITE);
        self.sort_button(ui, rect(hdr.right() - 32., hdr.top(), 30., 30.), tr("Sort"));
        ui.space(10.);
        let (label, context) = self.likes_context(&l.title, &l.uri);
        self.apple_track_table(ui, &label, &context, &l.tracks, true, false);
    }

    /// Clean Apple Music 4-column table (`Title`, `Artist`, `Album`, `Time`) with
    /// alternating dark row bands, tiny amber dot on left of playing/favorited tracks, and `...`.
    fn apple_track_table(&mut self, ui: &mut Ui, ctx_label: &str, ctx_uri: &str, tracks: &[Track], show_cover: bool, show_num: bool) {
        let w = ui.available_width();
        let dot_w = 18.;
        let dur_w = 72.;
        let rest = (w - dot_w - dur_w).max(200.);
        let col_title = rest * 0.44;
        let col_artist = rest * 0.27;
        let col_album = (rest - col_title - col_artist).max(60.);

        // Table header
        let th = row(ui, 26.);
        let tx = th.left() + dot_w;
        text(ui, rect(tx, th.top(), col_title, 22.), tr("Title"), 11.5, Weight::Medium, TEXT_MUTED);
        text(ui, rect(tx + col_title + 8., th.top(), col_artist - 8., 22.), tr("Artist"), 11.5, Weight::Medium, TEXT_MUTED);
        text(ui, rect(tx + col_title + col_artist + 8., th.top(), col_album - 8., 22.), tr("Album"), 11.5, Weight::Medium, TEXT_MUTED);
        right(ui, rect(th.right() - dur_w, th.top(), dur_w - 28., 22.), tr("Time"), 11.5, Weight::Medium, TEXT_MUTED);
        ui.painter().fill(rect(th.left(), th.bottom() - 1., w, 1.), 0., Color::white(0.08));

        let row_h = if show_cover { 48. } else { 42. };
        for (idx, t) in tracks.iter().enumerate() {
            let r_box = row(ui, row_h);
            let is_cur = self.current(&t.uri);
            let liked = self.saved(&t.uri);
            let (r, h) = hit(ui, ("am-row", ctx_uri, idx, &t.uri), r_box, item_title(&t.uri, &t.title));
            self.v.right_targets.push((r_box, Menu::track(t.clone(), Some((ctx_label.to_owned(), ctx_uri.to_owned())))));

            // Signature alternating dark row bands
            let bg = if is_cur {
                ROW_ACTIVE
            } else if idx % 2 == 1 {
                ROW_ALT
            } else {
                Color::TRANSPARENT
            };
            if bg.a > 0.0 || h > 0.01 {
                ui.painter().fill(r_box, 5., if h > 0.01 { bg.lerp(Color::white(0.08), h) } else { bg });
            }

            // Tiny amber dot on left margin for active/favorited tracks (exact Screenshots 3 & 5)
            if is_cur || liked {
                let dot_c = if is_cur { APPLE_ACCENT } else { APPLE_GOLD };
                ui.painter().fill(Rect::from_center_size(vec2(r_box.left() + 8., r_box.center().y), Vec2::splat(4.5)), Corner::Capsule, dot_c);
            }

            let mut x = r_box.left() + dot_w;
            if show_cover {
                let cz = 34.;
                self.cover(ui, rect(x, r_box.center().y - cz * 0.5, cz, cz), &t.art, false, Icon::Music);
                x += cz + 12.;
            } else if show_num {
                text(ui, rect(x, r_box.top(), 24., row_h), &format!("{}", idx + 1), 12.5, Weight::Regular, if is_cur { APPLE_ACCENT } else { TEXT_MUTED });
                x += 26.;
            }
            let title_w = (r_box.left() + dot_w + col_title - x - 6.).max(40.);
            let title_col = if is_cur { APPLE_ACCENT } else { Color::WHITE };
            text(ui, rect(x, r_box.top(), title_w, row_h), item_title(&t.uri, &t.title), 13., if is_cur { Weight::Semibold } else { Weight::Regular }, title_col);

            let ax = r_box.left() + dot_w + col_title + 8.;
            text(ui, rect(ax, r_box.top(), col_artist - 12., row_h), &t.artist_names, 12.5, Weight::Regular, TEXT_MUTED);

            let alx = r_box.left() + dot_w + col_title + col_artist + 8.;
            let al_name = t.album.as_ref().map(|al| al.name.as_str()).unwrap_or("");
            text(ui, rect(alx, r_box.top(), col_album - 12., row_h), al_name, 12.5, Weight::Regular, TEXT_MUTED);

            right(ui, rect(r_box.right() - dur_w, r_box.top(), dur_w - 30., row_h), &format_ms(t.duration_ms), 12., Weight::Regular, TEXT_MUTED);
            let more_r = rect(r_box.right() - 26., r_box.center().y - 12., 24., 24.);
            if h > 0.05 || is_cur {
                if icon(ui, ("am-rmore", idx), more_r, Icon::Ellipsis, tr("More options"), false) {
                    self.popup(ui.ctx, Menu::track(t.clone(), Some((ctx_label.to_owned(), ctx_uri.to_owned()))));
                }
            }
            if r.clicked() {
                self.play_index(ctx_label, ctx_uri, tracks, idx, ui.ctx.time);
            } else if r.secondary_clicked {
                self.popup(ui.ctx, Menu::track(t.clone(), Some((ctx_label.to_owned(), ctx_uri.to_owned()))));
            }
        }
    }

    // -------------------------------------------------------------------------
    // Floating navigation + bottom capsule (exact match across all 6 screenshots)
    // -------------------------------------------------------------------------
    fn apple_floating_nav(&mut self, ctx: &mut Context, main: Rect, shown: f32) {
        let nav_rect = rect(main.left() + 14., main.top() + 10., 64., 30.);
        let id_l = Id::new("apple-float-nav");
        let layer_l = ctx.layer(id_l, Order::Bar);
        let mut ui_l = Ui::new(ctx, layer_l, id_l, nav_rect);
        ui_l.opacity = shown;
        ui_l.painter().fill(nav_rect, Corner::Capsule, Color::black(0.32));
        ui_l.painter().stroke(nav_rect, Corner::Capsule, 1., Color::white(0.08));
        self.history_buttons(&mut ui_l, sub(nav_rect, 3., 0., 58., 30.));

        let util_rect = rect(main.right() - 80., main.top() + 10., 66., 30.);
        let id_r = Id::new("apple-float-util");
        let layer_r = ctx.layer(id_r, Order::Bar);
        let mut ui_r = Ui::new(ctx, layer_r, id_r, util_rect);
        ui_r.opacity = shown;
        ui_r.painter().fill(util_rect, Corner::Capsule, Color::black(0.32));
        ui_r.painter().stroke(util_rect, Corner::Capsule, 1., Color::white(0.08));
        self.pitch_bar_button(&mut ui_r, sub(util_rect, 3., 0., 30., 30.));
        if icon(&mut ui_r, "apple-devices", sub(util_rect, 33., 0., 30., 30.), Icon::Cast, tr("Devices"), self.v.pane == Pane::Connect) {
            self.flip(Pane::Connect);
        }
    }

    fn apple_bottom_pill(&mut self, ctx: &mut Context, a: Rect, shown: f32) {
        let mut vol_btn_rect = Rect::default();
        let vol_id = apple_vol_popup_id();
        Panel::new("apple-bottom-pill", a)
            .order(Order::Bar)
            .padding(0.)
            .corner(Corner::Capsule)
            .material(Material { tint: Some(PILL_BG.fade(0.95)), shadow: 0.36, ..Material::REGULAR })
            .show(ctx, |ui| {
                ui.opacity = shown;
                ui.painter().stroke(a, Corner::Capsule, 1., Color::white(0.14));
                self.player_wheel(ui, a);

                let w = a.width();
                let cy = a.center().y;
                let left_w = if w < 540. { 134. } else { 154. };
                let right_w = if w < 540. { 92. } else { 104. };

                let st = self.audio.clone();
                let repeat_ic = match st.repeat {
                    RepeatMode::Track => Icon::RepeatOne,
                    _ => Icon::Repeat,
                };
                let step = if w < 540. { 24. } else { 27. };
                let lx = a.left() + 18.;
                let controls: [(Icon, &str, bool, f32); 5] = [
                    (Icon::Shuffle, tr("Shuffle"), st.shuffle, 14.),
                    (Icon::SkipBack, tr("Previous"), false, 15.),
                    (if st.is_playing() { Icon::Pause } else { Icon::Play }, if st.is_playing() { tr("Pause") } else { tr("Play") }, false, 18.),
                    (Icon::SkipForward, tr("Next"), false, 15.),
                    (repeat_ic, tr("Repeat"), st.repeat != RepeatMode::Off, 14.),
                ];
                for (i, (ic, tip, active, sz)) in controls.into_iter().enumerate() {
                    let br = Rect::from_center_size(vec2(lx + i as f32 * step + 12., cy), Vec2::splat(26.));
                    let (r, hv) = hit(ui, ("apple-ctl", i), br, tip);
                    if hv > 0.01 {
                        ui.painter().fill(br, Corner::Capsule, Color::white(0.08 * hv));
                    }
                    let tint = if active { APPLE_ACCENT } else { Color::hex(0xe5e5ea).lerp(Color::WHITE, hv) };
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

                // Center block: track art + metadata + thin bottom scrub bar (or white Apple logo when idle)
                let mid_l = a.left() + left_w;
                let mid_r = a.right() - right_w;
                let mid_w = (mid_r - mid_l).max(100.);
                if let Some(song) = st.now_playing.as_ref() {
                    let track_box = rect(mid_l, a.top() + 5., mid_w, a.height() - 10.);
                    let art_r = sub(track_box, 0., (track_box.height() - 34.) * 0.5 - 2., 34., 34.);
                    self.now_cover(ui, art_r);

                    let more_r = rect(track_box.right() - 24., track_box.center().y - 12., 24., 24.);
                    let text_l = art_r.right() + 10.;
                    let text_w = (more_r.left() - text_l - 6.).max(40.);
                    let hit_r = rect(art_r.left(), track_box.top(), (more_r.left() - art_r.left()).max(40.), track_box.height() - 7.);
                    let (cap_r, _) = hit(ui, "apple-pill-track", hit_r, tr("Expand player"));
                    let title = item_title(&song.uri, &song.title);
                    let artist = song.artists.iter().map(|ar| ar.name.as_str()).collect::<Vec<_>>().join(", ");
                    let sub_line = match song.album.as_ref().map(|al| al.name.as_str()).filter(|n| !n.is_empty()) {
                        Some(al) if !artist.is_empty() => format!("{artist} — {al}"),
                        _ => artist,
                    };
                    let t_rect = rect(text_l, track_box.top() + 2., text_w, 17.);
                    if song.explicit {
                        let tw = ui.ctx.measure(title, 12., Weight::Semibold).x.min(text_w - 18.);
                        text(ui, rect(t_rect.left(), t_rect.top(), tw + 2., 17.), title, 12., Weight::Semibold, Color::WHITE);
                        explicit_badge(ui, rect(t_rect.left() + tw + 4., t_rect.top() + 1., 13., 15.));
                    } else {
                        text(ui, t_rect, title, 12., Weight::Semibold, Color::WHITE);
                    }
                    text(ui, rect(text_l, track_box.top() + 18., text_w, 15.), &sub_line, 10.5, Weight::Regular, Color::hex(0xa2a2aa));
                    if cap_r.clicked() && !self.v.expanded {
                        self.expand_player();
                    } else if cap_r.secondary_clicked {
                        self.song_menu(ui.ctx);
                    }
                    if icon(ui, "apple-pill-more", more_r, Icon::Ellipsis, tr("More options"), false) {
                        self.song_menu(ui.ctx);
                    }

                    // Thin bottom scrub line
                    let duration = st.duration_ms.max(1);
                    let live_frac = if st.duration_ms > 0 { (st.position_ms as f32 / duration as f32).clamp(0., 1.) } else { 0. };
                    let frac = self.v.seek.unwrap_or(live_frac).clamp(0., 1.);
                    let scrub_hit = rect(art_r.left(), a.bottom() - 11., track_box.width(), 11.);
                    let sr = ui.ctx.interact(ui.make_id("apple-pill-seek"), scrub_hit, ui.clip, ui.layer, Sense::Drag);
                    let line_h = if sr.hovered || sr.held { 3.5 } else { 2. };
                    let bar_y = a.bottom() - 4.5 - line_h * 0.5;
                    let track_line = rect(art_r.left(), bar_y, track_box.width(), line_h);
                    ui.painter().fill(track_line, Corner::Capsule, Color::white(0.18));
                    if frac > 0.001 {
                        ui.painter().fill(rect(track_line.left(), track_line.top(), track_line.width() * frac, line_h), Corner::Capsule, Color::WHITE);
                    }
                    if let Some(p) = sr.pointer.filter(|_| (sr.hovered || sr.held) && st.duration_ms > 0) {
                        let p_frac = ((p.x - track_line.left()) / track_line.width().max(1.)).clamp(0., 1.);
                        if sr.held || sr.pressed { self.v.seek = Some(p_frac); }
                        if sr.hovered && !sr.held {
                            tooltip(ui.ctx, sr.id, rect(p.x, scrub_hit.top(), 1., scrub_hit.height()), &format_ms((duration as f32 * p_frac) as u64));
                        }
                    }
                    if sr.released && st.duration_ms > 0 {
                        let target_frac = self.v.seek.take().unwrap_or(frac);
                        self.seek_active((duration as f32 * target_frac) as u64);
                    }
                } else {
                    ui.painter().icon(vec2(a.center().x, cy), 20., Icon::AppleMusicLogo, Color::white(0.82));
                }

                // Right cluster: Lyrics, Queue, Speaker
                let r_step = if w < 540. { 25. } else { 29. };
                let mut rx = a.right() - 16. - 26.;
                let remote = self.remote_target().map(str::to_owned);
                let locked = self.remote_volume_locked();
                let cur_vol = remote
                    .as_deref()
                    .and_then(|id| self.v.connect_volume.as_ref().filter(|rv| rv.target == id).map(|rv| rv.value))
                    .unwrap_or(self.audio.volume);
                let spk_ic = if cur_vol <= 0.001 { Icon::VolumeX } else if cur_vol < 0.5 { Icon::VolumeLow } else { Icon::Volume };
                vol_btn_rect = Rect::from_center_size(vec2(rx + 13., cy), Vec2::splat(26.));
                let vol_open = ui.ctx.popup_open(vol_id);
                if ui.add_enabled(!locked, |ui| icon(ui, "apple-vol-btn", vol_btn_rect, spk_ic, tr("Volume"), vol_open)) {
                    ui.ctx.toggle_popup(vol_id);
                }

                rx -= r_step;
                if icon(ui, "apple-queue", Rect::from_center_size(vec2(rx + 13., cy), Vec2::splat(26.)), Icon::MusicQueue, tr("Queue"), self.v.pane == Pane::Queue) {
                    self.flip(Pane::Queue);
                }

                rx -= r_step;
                let l_rect = Rect::from_center_size(vec2(rx + 13., cy), Vec2::splat(26.));
                let lyrics_on = self.v.lyrics_open || self.v.pane == Pane::Lyrics;
                if lyrics_on {
                    ui.painter().fill(l_rect, 7., APPLE_ACCENT.fade(0.22));
                }
                if icon(ui, "apple-lyrics", l_rect, Icon::Lyrics, tr("Lyrics"), lyrics_on) {
                    self.v.lyrics_open = !lyrics_on;
                    if !self.v.lyrics_open && self.v.pane == Pane::Lyrics {
                        self.v.pane = Pane::None;
                    }
                }
            });

        if ctx.popup_open(vol_id) && shown > 0.5 && vol_btn_rect.width() > 0. {
            let pop = rect(
                (vol_btn_rect.center().x - 86.).clamp(ctx.screen.left() + 12., ctx.screen.right() - 184.),
                vol_btn_rect.top() - 56.,
                172.,
                46.,
            );
            Panel::new("apple-vol-panel", pop)
                .order(Order::Popup)
                .padding(8.)
                .corner(14.)
                .material(Material { tint: Some(Color::hex(0x2c2c30).fade(0.96)), shadow: 0.25, ..Material::REGULAR })
                .show(ctx, |ui| {
                    ui.painter().stroke(pop, 14., 1., Color::white(0.14));
                    self.volume(ui, sub(pop, 8., 7., pop.width() - 16., 32.));
                });
            if ctx.input.pressed && ctx.input.pointer.is_some_and(|p| !pop.contains(p) && !vol_btn_rect.contains(p)) {
                ctx.close_popups();
            }
        }
    }
}
