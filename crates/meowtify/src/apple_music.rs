//! Authentic flat matte Apple Music web/desktop layout (zero unnecessary glass/blur effects).
//! Matches the exact Apple Music desktop proportions, #58C3EE sky-blue accent, #252527 sidebar
//! (Search, Home, New / Library / Playlists: All Playlists & Liked Songs only), #1F1F1F canvas,
//! crisp table header dividers, gold star favorite markers, and flat bottom floating capsule.
use super::*;
use crate::changes::Change;
use crate::library::item_line;
use crate::pages::is_liked;
use menus::Menu;
use rust_glass::geometry::lerp;
use shell::{PAGE_MIN, RAIL, SLIDE};
use std::hash::Hash;

const SIDE_W: f32 = 256.;
const PILL_H: f32 = 52.;
const PILL_BOTTOM: f32 = 16.;
const HAIRLINE: f32 = 0.08;
const APPLE_ACCENT: Color = Color::hex(0x58c3ee);
const STAR_RED: Color = Color::hex(0xfa2d48);
const APPLE_GOLD: Color = Color::hex(0xf5c542);
const CANVAS_BG: Color = Color::hex(0x1f1f1f);
const SIDE_BG: Color = Color::hex(0x252527);
const PILL_BG: Color = Color::hex(0x262629);
const ROW_ALT: Color = Color::hex(0x232325);
const ROW_ACTIVE: Color = Color::hex(0x303033);
const TEXT_MUTED: Color = Color::hex(0x98989d);

fn apple_vol_popup_id() -> Id {
    Id::new("apple-vol-popup")
}

/// Pure white rounded square with centered red 5-point star (Apple Music Favorites cover).
fn draw_favorites_art(ui: &mut Ui, a: Rect, radius: f32) {
    let mut p = ui.painter();
    p.fill(a, radius, Color::hex(0xebebee));
    p.icon(a.center(), a.width().min(a.height()) * 0.50, Icon::Star, STAR_RED);
}

impl Desk {
    pub(crate) fn apple_music_layout(&mut self, ctx: &mut Context) {
        let s = ctx.screen;
        self.v.library_typing = false;
        self.v.playlist_find_typing = false;
        let strip = 0.;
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

        let pill_w = (main.width() - 96.).clamp(480., 660.).min((main.width() - 24.).max(320.));
        let pill_rect = rect(
            main.center().x - pill_w * 0.5,
            main.bottom() - PILL_BOTTOM - PILL_H,
            pill_w,
            PILL_H,
        );
        let list_find = self.v.playlist_find_open && self.can_find() && expand < 0.5 && !lyrics_mode;
        let list_find_w = (main.width() - 200.).clamp(240., 400.);
        let list_find_rect = rect(main.right() - list_find_w - 92., main.top() + 8., list_find_w, 34.);
        self.v.floating = [
            pill_rect,
            if covers && pane_mode { side } else { Rect::default() },
            if list_find { list_find_rect } else { Rect::default() },
            Rect::default(),
        ];

        if expand < 0.999 {
            let main_inner = Rect {
                min: vec2(main.left() + 44., main.top()),
                max: vec2((main.right() - 44.).max(main.left() + 200.), main.bottom()),
            };
            match song.as_ref().filter(|_| lyrics_mode) {
                Some(song) => self.lyrics_page(
                    ctx,
                    Rect { min: main.min + vec2(0., 46.), max: vec2(main.max.x, pill_rect.top() - 10.) },
                    song,
                    1. - expand,
                ),
                // Real 44px horizontal margin on BOTH left and right sides away from sidebar and window edge
                None => self.content(ctx, main_inner, (1. - expand * 2.).max(0.), (46., 92.), (0., 24.), 1., 0.),
            }
            self.v.page_targets = self.v.right_targets.len();

            // Minimal flat top utility icons (zero dark glass capsules)
            self.apple_floating_nav(ctx, main, 1. - expand);

            // Flat matte solid sidebar (#252527) with crisp 1px divider
            let sb_fill = if self.extra.apple_artwork_tint {
                Color::hex(0x202022).fade(0.84)
            } else {
                SIDE_BG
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

            // Flat crisp floating bottom capsule (no blurred glass smear)
            self.apple_bottom_pill(ctx, pill_rect, 1. - expand);
        } else {
            self.dj_button(rect(-99., -99., 32., 32.));
        }

        if expand > 0.001 {
            let color = self.cover_color(song.as_ref().map(|t| (&t.art, t.color)));
            let top = color.lerp(CANVAS_BG, if self.extra.apple_artwork_tint { 0.25 } else { 0.45 }).fade(expand);
            ctx.background().gradient(s, 0., top, Color::hex(0x141416).fade(expand), vec2(0.15, 1.));
            let right = if pane_mode { side.left() } else { s.right() };
            self.stage(ctx, Rect { min: vec2(26., strip + 16.), max: vec2(right - 26., s.bottom() - 16.) }, expand);
        }

        if pane > 0.001 {
            let p_id = Id::new("apple-inspector");
            let p_layer = ctx.layer(p_id, Order::Bar);
            let mut p_ui = Ui::new(ctx, p_layer, p_id, side);
            p_ui.clip = side;
            p_ui.painter().fill(side, 0., Color::hex(0x232325));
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
            // Library > Songs routes to LIKED (table only), while Playlists > Liked Songs routes to LIKED_SONGS_URI (cover header + table)
            (Route::Item(u, _), Some(Page::List(l))) => {
                if u == LIKED {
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

    /// Clean spacious sidebar matching the real Apple Music web/desktop screenshot 1:1:
    /// ONLY Search, Home, New -> Library -> Playlists (All Playlists & Liked Songs only!).
    fn apple_sidebar(&mut self, ui: &mut Ui, a: Rect) {
        let w = a.width();
        ui.painter().icon(vec2(a.left() + 30., a.top() + 30.), 22., Icon::AppleMusicLogo, Color::WHITE);
        text(ui, sub(a, 47., 14., w - 72., 32.), "Meowtify", 19., Weight::Bold, Color::WHITE);

        let mut y = 74.;
        let search_open = matches!(self.route, Route::Search(_)) || self.v.focus_search;
        if search_open {
            ui.in_rect("apple-find", sub(a, 16., y, w - 32., 32.), |ui| {
                let usual = std::mem::replace(&mut ui.ctx.theme.control_height, 32.);
                self.search_box(ui, w - 32., tr("Search"));
                ui.ctx.theme.control_height = usual;
            });
            y += 42.;
        } else {
            if self.apple_nav_row(ui, "apple-search-btn", sub(a, 12., y, w - 24., 34.), Icon::Search, tr("Search"), false) {
                self.v.focus_search = true;
                self.visit(Route::Search(String::new()));
            }
            y += 36.;
        }

        let top_nav: [(Icon, &str, Route, bool); 2] = [
            (Icon::Home, "Home", Route::home(), matches!(self.route, Route::Home(_))),
            (Icon::Sparkles, "New", Route::Releases, self.route == Route::Releases),
        ];
        for (idx, (ic, label, route, active)) in top_nav.into_iter().enumerate() {
            if self.apple_nav_row(ui, ("apple-top", idx), sub(a, 12., y, w - 24., 34.), ic, tr(label), active) {
                self.visit(route);
            }
            y += 36.;
        }

        y += 22.;
        text(ui, sub(a, 24., y, w - 40., 18.), tr("Library"), 11., Weight::Semibold, Color::hex(0x8e8e93));
        y += 24.;

        let lib_active = self.route == Route::library();
        let lib_nav: [(Icon, &str, u8, bool); 5] = [
            (Icon::Clock, "Recently Added", 0, self.route == Route::Listening),
            (Icon::Mic, "Artists", 1, lib_active && self.v.kind == Some(2)),
            (Icon::Library, "Albums", 2, lib_active && self.v.kind == Some(1)),
            (Icon::Music, "Songs", 3, self.route.uri() == LIKED),
            (Icon::Folder, "Local files", 4, self.route == Route::Files),
        ];
        for (ic, label, act, active) in lib_nav {
            if self.apple_nav_row(ui, ("apple-lib", act), sub(a, 12., y, w - 24., 34.), ic, tr(label), active) {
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
                    3 => self.visit(Route::item(LIKED)),
                    _ => self.visit(Route::Files),
                }
            }
            y += 35.;
        }

        y += 22.;
        text(ui, sub(a, 24., y, w - 68., 18.), tr("Playlists"), 11., Weight::Semibold, Color::hex(0x8e8e93));
        if icon(ui, "apple-create", sub(a, w - 40., y - 3., 24., 24.), Icon::Plus, tr("Create playlist"), false) {
            self.popup(ui.ctx, Menu::Create);
        }
        y += 24.;

        // User explicitly wants Playlists NOT dumped into sidebar — click All Playlists to browse all!
        let all_pl_active = lib_active && self.v.kind == Some(0);
        if self.apple_nav_row(ui, "apple-all-pl", sub(a, 12., y, w - 24., 34.), Icon::List, tr("All Playlists"), all_pl_active) {
            self.v.kind = Some(0);
            self.visit(Route::library());
        }
        y += 35.;

        let fav_active = self.route.uri() == LIKED_SONGS_URI;
        if self.apple_nav_row(ui, "apple-fav-pl", sub(a, 12., y, w - 24., 34.), Icon::Star, tr("Liked Songs"), fav_active) {
            self.visit(Route::item(LIKED_SONGS_URI));
        }

        let _ = self.update_banner(ui, a);

        // Minimal bottom profile row + subtle Settings gear
        self.me(ui, sub(a, 20., a.height() - 42., 26., 26.));
        let name = match self.pages.get(&Route::Profile).map(AsRef::as_ref) {
            Some(Page::Profile(user)) => user.display_name.clone(),
            _ => String::new(),
        };
        if !name.is_empty() {
            text(ui, sub(a, 54., a.height() - 42., w - 102., 26.), &name, 13., Weight::Medium, Color::hex(0xe5e5ea));
        }
        if icon(ui, "apple-settings", sub(a, w - 42., a.height() - 43., 28., 28.), Icon::Gear, tr("Settings"), self.route == Route::Settings) {
            self.visit(Route::Settings);
        }
    }

    fn apple_nav_row(&self, ui: &mut Ui, key: impl Hash, item: Rect, ic: Icon, label: &str, active: bool) -> bool {
        let (r, h) = hit(ui, key, item, label);
        if active {
            ui.painter().fill(item, 8., Color::hex(0x363638));
        } else if h > 0.01 {
            ui.painter().fill(item, 8., Color::white(0.05 * h));
        }
        ui.painter().icon(vec2(item.left() + 18., item.center().y), 16.5, ic, APPLE_ACCENT);
        let tint = if active { Color::WHITE } else { Color::hex(0xe0e0e4) };
        text(ui, sub(item, 40., 0., item.width() - 48., item.height()), label, 13.5, if active { Weight::Semibold } else { Weight::Regular }, tint);
        r.clicked()
    }

    fn apple_rail(&mut self, ui: &mut Ui, a: Rect) {
        let cx = a.width() * 0.5;
        ui.painter().icon(vec2(a.left() + cx, a.top() + 26.), 22., Icon::AppleMusicLogo, Color::WHITE);
        if icon(ui, "apple-unfold", sub(a, cx - 14., 54., 28., 28.), Icon::Sidebar, tr("Open library"), false) {
            self.fold_library(false);
        }
        if icon(ui, "apple-rail-home", sub(a, cx - 14., 96., 28., 28.), Icon::Home, tr("Home"), matches!(self.route, Route::Home(_))) {
            self.visit(Route::home());
        }
        if icon(ui, "apple-rail-lib", sub(a, cx - 14., 134., 28., 28.), Icon::List, tr("All Playlists"), self.route == Route::library()) {
            self.v.kind = Some(0);
            self.visit(Route::library());
        }
        if icon(ui, "apple-rail-settings", sub(a, cx - 15., a.height() - 40., 30., 30.), Icon::Gear, tr("Settings"), self.route == Route::Settings) {
            self.visit(Route::Settings);
        }
    }

    // -------------------------------------------------------------------------
    // Home: bold title, tall portrait Top Picks, clean square shelves
    // -------------------------------------------------------------------------
    pub(crate) fn apple_music_home(&mut self, ui: &mut Ui, route: &Route, p: Option<&Page>) {
        ui.spacing = 0.;
        ui.space(12.);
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
            ui.space(12.);
            let full_w = ui.available_width();
            let gap = 18.;
            let cols = if full_w >= 1100. { 5 } else if full_w >= 820. { 4 } else { 3 };
            let card_w = ((full_w - gap * (cols - 1) as f32) / cols as f32).max(150.);
            let card_h = (card_w * 1.32).min(340.);
            let strip = row(ui, card_h);
            for (idx, c) in pick_source.iter().take(cols).enumerate() {
                let b = sub(strip, idx as f32 * (card_w + gap), 0., card_w, card_h);
                self.apple_tall_card(ui, ("am-pick", idx, &c.uri), b, c);
            }
            ui.space(28.);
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
        let (r, _) = hit(ui, key, b, title);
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
            let top_scrim = Rect { min: b.min, max: vec2(b.right(), b.top() + 50.) };
            ui.painter().gradient(top_scrim, rr, Color::black(0.32), Color::black(0.), vec2(0., 1.));
            let scrim = Rect { min: vec2(b.left(), b.top() + b.height() * 0.46), max: b.max };
            ui.painter().gradient(scrim, rr, Color::black(0.), Color::black(0.84), vec2(0., 1.));
            ui.painter().icon(vec2(b.right() - 20., b.top() + 18.), 14., Icon::AppleMusicLogo, Color::white(0.92));
            if !subtitle.is_empty() {
                text(ui, sub(b, 14., b.height() - 48., b.width() - 28., 16.), &subtitle, 11., Weight::Medium, Color::white(0.80));
            }
            text(ui, sub(b, 14., b.height() - 30., b.width() - 28., 22.), title, 14.5, Weight::Bold, Color::WHITE);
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
        let gap = 18.;
        let cols = if full_w >= 1100. { 6 } else if full_w >= 860. { 5 } else { 4 };
        let card_w = ((full_w - gap * (cols - 1) as f32) / cols as f32).clamp(138., 210.);
        let strip = row(ui, card_w + 46.);
        for (idx, c) in cards.iter().take(cols).enumerate() {
            let b = sub(strip, idx as f32 * (card_w + gap), 0., card_w, card_w + 44.);
            self.apple_square_card(ui, ("am-card", title, idx, &c.uri), b, card_w, c);
        }
        ui.space(24.);
    }

    fn apple_square_card(&mut self, ui: &mut Ui, key: impl Hash, b: Rect, z: f32, c: &Card) {
        let art = sub(b, 0., 0., z, z);
        let title_s = item_title(&c.uri, &c.title);
        let sub_s = strip_html(&c.subtitle);
        let (r, _) = hit(ui, key, b, title_s);
        self.v.right_targets.push((b, self.card_target(c)));
        if is_liked(&c.uri) {
            draw_favorites_art(ui, art, 8.);
        } else {
            self.cover(ui, art, &c.art, c.round, Icon::Music);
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
    // Recently Added: 6-col flat square cover grid
    // -------------------------------------------------------------------------
    fn apple_recently_added_page(&mut self, ui: &mut Ui) {
        ui.spacing = 0.;
        ui.space(12.);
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
        let gap = 18.;
        let cols = if full_w >= 1120. { 6 } else if full_w >= 880. { 5 } else { 4 };
        let z = ((full_w - gap * (cols - 1) as f32) / cols as f32).max(120.);
        for (idx, b) in cells(ui, cards.len(), cols, vec2(gap, 22.), z + 44.) {
            self.apple_square_card(ui, ("am-recent", idx, &cards[idx].uri), b, z, &cards[idx]);
        }
    }

    // -------------------------------------------------------------------------
    // All Playlists / Albums / Artists clean grid
    // -------------------------------------------------------------------------
    fn apple_library_page(&mut self, ui: &mut Ui, route: &Route) {
        ui.spacing = 0.;
        ui.space(12.);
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
        for (idx, b) in cells(ui, items.len(), cols, vec2(gap, 24.), z + 44.) {
            let it = &items[idx];
            let art = sub(b, 0., 0., z, z);
            let title = item_title(&it.uri, &it.name);
            let round = it.kind == LibraryKind::Artist;
            let (r, _) = hit(ui, ("am-lib-card", idx, &it.uri), b, title);
            self.v.right_targets.push((b, Menu::library_item(it)));
            if it.kind == LibraryKind::LikedSongs {
                draw_favorites_art(ui, art, 8.);
            } else if it.kind == LibraryKind::Folder {
                folder_art(ui, art);
            } else {
                self.cover(ui, art, &it.art, round, Icon::Music);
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

    fn apple_new_page(&mut self, ui: &mut Ui, p: &CardPage) {
        self.releases_seen();
        ui.spacing = 0.;
        ui.space(12.);
        let hdr = row(ui, 42.);
        text(ui, hdr, tr("New"), 32., Weight::Bold, Color::WHITE);
        ui.space(14.);
        let sub_hdr = row(ui, 24.);
        text(ui, sub_hdr, tr("Latest Releases"), 17., Weight::Bold, Color::WHITE);
        ui.space(12.);
        let full_w = ui.available_width();
        let gap = 18.;
        let cols = if full_w >= 1120. { 6 } else if full_w >= 880. { 5 } else { 4 };
        let z = ((full_w - gap * (cols - 1) as f32) / cols as f32).max(130.);
        for (idx, b) in cells(ui, p.cards.len(), cols, vec2(gap, 22.), z + 44.) {
            self.apple_square_card(ui, ("am-new", idx, &p.cards[idx].uri), b, z, &p.cards[idx]);
        }
    }

    // -------------------------------------------------------------------------
    // Playlist / Favorites detail (EXACT match to media_1798615388583_2ab770af.jpg)
    // -------------------------------------------------------------------------
    fn apple_playlist_page(&mut self, ui: &mut Ui, l: &PlaylistPage) {
        ui.spacing = 0.;
        ui.space(14.);
        let w = ui.available_width();
        let cover_z = if w < 720. { 180. } else { 248. };
        let header = row(ui, cover_z);
        let cov = sub(header, 0., 0., cover_z, cover_z);
        if is_liked(&l.uri) {
            draw_favorites_art(ui, cov, 10.);
        } else {
            self.cover(ui, cov, &l.art, false, Icon::Music);
        }

        let tx = cover_z + 32.;
        let tw = (w - tx - 44.).max(120.);
        let title = item_title(&l.uri, &l.title);
        let ty = header.top() + cover_z * 0.44 - 16.;
        let title_r = rect(header.left() + tx, ty, tw, 36.);
        text(ui, title_r, title, 28., Weight::Bold, Color::WHITE);
        let t_meas = ui.ctx.measure(title, 28., Weight::Bold).x.min(tw - 22.);
        ui.painter().icon(vec2(title_r.left() + t_meas + 14., title_r.center().y), 11., Icon::Star, APPLE_GOLD);
        if !l.owner.is_empty() && !is_liked(&l.uri) {
            text(ui, rect(header.left() + tx, ty + 34., tw, 20.), &l.owner, 14., Weight::Medium, APPLE_ACCENT);
        }

        // Bottom edge of cover: [Shuffle 34px circle] [Play crisp white pill] [Check/Save 34px circle]
        let (label, context) = self.likes_context(&l.title, &l.uri);
        let on = self.audio.is_context_active(&context);
        let ay = header.bottom() - 36.;
        let mut ax = header.left() + tx;
        if l.tracks.len() > 1 {
            let sr = rect(ax, ay, 34., 34.);
            let (shr, _) = hit(ui, "am-pl-shuffle", sr, tr("Shuffle"));
            ui.painter().fill(sr, Corner::Capsule, Color::hex(0x323235));
            ui.painter().icon(sr.center(), 14.5, Icon::Shuffle, if on && self.audio.shuffle { APPLE_ACCENT } else { Color::WHITE });
            if shr.clicked() {
                if on {
                    self.toggle_shuffle_active();
                } else {
                    self.start_collection(&label, &context, &l.tracks, Some(ui.ctx.frame as usize % l.tracks.len()));
                }
            }
            ax += 44.;
        }
        let play_lbl = if on && self.audio.is_playing() { tr("Pause") } else { tr("Play") };
        let pw = (ui.ctx.measure(play_lbl, 13.5, Weight::Bold).x + 48.).clamp(106., 148.);
        let pr_rect = rect(ax, ay, pw, 34.);
        let (pr, _) = hit(ui, "am-pl-play", pr_rect, play_lbl);
        ui.painter().fill(pr_rect, Corner::Capsule, Color::hex(0xf4f4f6));
        ui.painter().icon(vec2(pr_rect.left() + 23., pr_rect.center().y), 13.5, if on && self.audio.is_playing() { Icon::Pause } else { Icon::Play }, Color::hex(0x111113));
        text(ui, sub(pr_rect, 36., 0., pw - 42., 34.), play_lbl, 13.5, Weight::Bold, Color::hex(0x111113));
        if pr.clicked() {
            if on { self.toggle() } else { self.start_collection(&label, &context, &l.tracks, None) }
        }
        ax += pw + 10.;

        let saved = self.saved(&l.uri) || is_liked(&l.uri);
        let ck = rect(ax, ay, 34., 34.);
        let (ckr, _) = hit(ui, "am-pl-save", ck, if saved { tr("Saved") } else { tr("Save") });
        ui.painter().fill(ck, Corner::Capsule, Color::hex(0x323235));
        ui.painter().icon(ck.center(), 14., if saved { Icon::Check } else { Icon::Plus }, Color::WHITE);
        if ckr.clicked() && !is_liked(&l.uri) {
            let item = LibraryItem { name: l.title.clone(), uri: l.uri.clone(), kind: LibraryKind::Playlist, art: l.art.clone(), ..Default::default() };
            self.change(ui.ctx, Change::Save(item, !saved));
        }

        // Top-right flat circular More button
        let mr = rect(header.right() - 32., header.top(), 32., 32.);
        let (mres, _) = hit(ui, "am-pl-more", mr, tr("More options"));
        ui.painter().fill(mr, Corner::Capsule, Color::hex(0x2c2c2f));
        ui.painter().icon(mr.center(), 14., Icon::Ellipsis, Color::WHITE);
        let own = !is_liked(&l.uri) && l.owner == "You";
        if mres.clicked() {
            self.popup(ui.ctx, Menu::Details(l.uri.clone(), l.title.clone(), own));
        }

        ui.space(26.);
        self.apple_track_table(ui, &label, &context, &l.tracks, true, false);
    }

    fn apple_album_page(&mut self, ui: &mut Ui, a: &AlbumPage) {
        ui.spacing = 0.;
        ui.space(14.);
        let w = ui.available_width();
        let cover_z = if w < 720. { 180. } else { 248. };
        let header = row(ui, cover_z);
        let cov = sub(header, 0., 0., cover_z, cover_z);
        self.cover(ui, cov, &a.art, false, Icon::Music);

        let tx = cover_z + 32.;
        let tw = (w - tx - 44.).max(120.);
        let ty = header.top() + cover_z * 0.36;
        text(ui, rect(header.left() + tx, ty, tw, 36.), &a.title, 28., Weight::Bold, Color::WHITE);
        if !a.artist_names.is_empty() {
            text(ui, rect(header.left() + tx, ty + 34., tw, 22.), &a.artist_names, 18., Weight::Medium, APPLE_ACCENT);
        }
        let meta = if a.year.is_empty() { a.album_type.clone() } else { format!("{} · {}", a.album_type, a.year) };
        text(ui, rect(header.left() + tx, ty + 58., tw, 18.), &meta, 12., Weight::Semibold, TEXT_MUTED);

        let on = self.audio.is_context_active(&a.uri);
        let ay = header.bottom() - 36.;
        let mut ax = header.left() + tx;
        if a.tracks.len() > 1 {
            let sr = rect(ax, ay, 34., 34.);
            let (shr, _) = hit(ui, "am-alb-shuffle", sr, tr("Shuffle"));
            ui.painter().fill(sr, Corner::Capsule, Color::hex(0x323235));
            ui.painter().icon(sr.center(), 14.5, Icon::Shuffle, if on && self.audio.shuffle { APPLE_ACCENT } else { Color::WHITE });
            if shr.clicked() {
                if on { self.toggle_shuffle_active() } else { self.start_collection(&a.title, &a.uri, &a.tracks, Some(ui.ctx.frame as usize % a.tracks.len())) }
            }
            ax += 44.;
        }
        let play_lbl = if on && self.audio.is_playing() { tr("Pause") } else { tr("Play") };
        let pw = (ui.ctx.measure(play_lbl, 13.5, Weight::Bold).x + 48.).clamp(106., 148.);
        let pr_rect = rect(ax, ay, pw, 34.);
        let (pr, _) = hit(ui, "am-alb-play", pr_rect, play_lbl);
        ui.painter().fill(pr_rect, Corner::Capsule, Color::hex(0xf4f4f6));
        ui.painter().icon(vec2(pr_rect.left() + 23., pr_rect.center().y), 13.5, if on && self.audio.is_playing() { Icon::Pause } else { Icon::Play }, Color::hex(0x111113));
        text(ui, sub(pr_rect, 36., 0., pw - 42., 34.), play_lbl, 13.5, Weight::Bold, Color::hex(0x111113));
        if pr.clicked() {
            if on { self.toggle() } else { self.start_collection(&a.title, &a.uri, &a.tracks, None) }
        }
        ax += pw + 10.;
        let saved = self.saved(&a.uri);
        let ck = rect(ax, ay, 34., 34.);
        let (ckr, _) = hit(ui, "am-alb-save", ck, if saved { tr("Saved") } else { tr("Save") });
        ui.painter().fill(ck, Corner::Capsule, Color::hex(0x323235));
        ui.painter().icon(ck.center(), 14., if saved { Icon::Check } else { Icon::Plus }, Color::WHITE);
        if ckr.clicked() {
            let item = LibraryItem { name: a.title.clone(), uri: a.uri.clone(), kind: LibraryKind::Album, art: a.art.clone(), ..Default::default() };
            self.change(ui.ctx, Change::Save(item, !saved));
        }

        ui.space(26.);
        self.apple_track_table(ui, &a.title, &a.uri, &a.tracks, false, true);
    }

    // -------------------------------------------------------------------------
    // Library > Songs: full-width table only with centered title
    // -------------------------------------------------------------------------
    fn apple_songs_page(&mut self, ui: &mut Ui, l: &PlaylistPage) {
        ui.spacing = 0.;
        ui.space(6.);
        let hdr = row(ui, 30.);
        center(ui, hdr, tr("Songs"), 15.5, Weight::Bold, Color::WHITE);
        self.sort_button(ui, rect(hdr.right() - 32., hdr.top(), 30., 30.), tr("Sort"));
        ui.space(10.);
        let (label, context) = self.likes_context(&l.title, &l.uri);
        self.apple_track_table(ui, &label, &context, &l.tracks, true, false);
    }

    /// Flat Apple Music 4-column table matching media_1798615388583_2ab770af.jpg:
    /// vertical `|` header dividers, alternating flat row bands, gold 5-pt star on left, always-visible `...`.
    fn apple_track_table(&mut self, ui: &mut Ui, ctx_label: &str, ctx_uri: &str, tracks: &[Track], show_cover: bool, show_num: bool) {
        let w = ui.available_width();
        let star_w = 22.;
        let dur_w = 88.;
        let rest = (w - star_w - dur_w).max(200.);
        let col_title = rest * 0.44;
        let col_artist = rest * 0.27;
        let col_album = (rest - col_title - col_artist).max(60.);

        // Table header with crisp vertical hairline dividers
        let th = row(ui, 26.);
        let tx = th.left() + star_w;
        text(ui, rect(tx, th.top(), col_title, 22.), tr("Title"), 11.5, Weight::Medium, TEXT_MUTED);
        ui.painter().fill(rect(tx + col_title, th.top() + 4., 1., 14.), 0., Color::white(0.10));
        text(ui, rect(tx + col_title + 10., th.top(), col_artist - 10., 22.), tr("Artist"), 11.5, Weight::Medium, TEXT_MUTED);
        ui.painter().fill(rect(tx + col_title + col_artist, th.top() + 4., 1., 14.), 0., Color::white(0.10));
        text(ui, rect(tx + col_title + col_artist + 10., th.top(), col_album - 10., 22.), tr("Album"), 11.5, Weight::Medium, TEXT_MUTED);
        ui.painter().fill(rect(th.right() - dur_w, th.top() + 4., 1., 14.), 0., Color::white(0.10));
        right(ui, rect(th.right() - dur_w, th.top(), dur_w - 30., 22.), tr("Time"), 11.5, Weight::Medium, TEXT_MUTED);

        let row_h = if show_cover { 52. } else { 42. };
        for (idx, t) in tracks.iter().enumerate() {
            let r_box = row(ui, row_h);
            let is_cur = self.current(&t.uri);
            let liked = self.saved(&t.uri);
            let (r, h) = hit(ui, ("am-row", ctx_uri, idx, &t.uri), r_box, item_title(&t.uri, &t.title));
            self.v.right_targets.push((r_box, Menu::track(t.clone(), Some((ctx_label.to_owned(), ctx_uri.to_owned())))));

            // Flat alternating bands (no glow/effects)
            let bg = if is_cur {
                ROW_ACTIVE
            } else if idx % 2 == 1 {
                ROW_ALT
            } else {
                Color::TRANSPARENT
            };
            if bg.a > 0.0 || h > 0.01 {
                ui.painter().fill(r_box, 5., if h > 0.01 && !is_cur { bg.lerp(Color::white(0.05), h) } else { bg });
            }

            // Tiny gold 5-point star on left edge for favorited/current songs
            if is_cur || liked {
                ui.painter().icon(vec2(r_box.left() + 9., r_box.center().y), 9., Icon::Star, APPLE_GOLD);
            }

            let mut x = r_box.left() + star_w;
            if show_cover {
                let cz = 38.;
                self.cover(ui, rect(x, r_box.center().y - cz * 0.5, cz, cz), &t.art, false, Icon::Music);
                x += cz + 12.;
            } else if show_num {
                text(ui, rect(x, r_box.top(), 24., row_h), &format!("{}", idx + 1), 12.5, Weight::Regular, if is_cur { APPLE_ACCENT } else { TEXT_MUTED });
                x += 26.;
            }
            let title_w = (r_box.left() + star_w + col_title - x - 8.).max(40.);
            let t_color = if is_cur { APPLE_ACCENT } else { Color::WHITE };
            text(ui, rect(x, r_box.top(), title_w, row_h), item_title(&t.uri, &t.title), 13., if is_cur { Weight::Semibold } else { Weight::Regular }, t_color);

            let ax = r_box.left() + star_w + col_title + 10.;
            text(ui, rect(ax, r_box.top(), col_artist - 14., row_h), &t.artist_names, 12.5, Weight::Regular, TEXT_MUTED);

            let alx = r_box.left() + star_w + col_title + col_artist + 10.;
            let al_name = t.album.as_ref().map(|al| al.name.as_str()).unwrap_or("");
            text(ui, rect(alx, r_box.top(), col_album - 14., row_h), al_name, 12.5, Weight::Regular, TEXT_MUTED);

            right(ui, rect(r_box.right() - dur_w, r_box.top(), dur_w - 30., row_h), &format_ms(t.duration_ms), 12., Weight::Regular, TEXT_MUTED);
            let more_r = rect(r_box.right() - 24., r_box.center().y - 12., 22., 22.);
            if icon(ui, ("am-rmore", idx), more_r, Icon::Ellipsis, tr("More options"), false) {
                self.popup(ui.ctx, Menu::track(t.clone(), Some((ctx_label.to_owned(), ctx_uri.to_owned()))));
            }
            if r.clicked() {
                self.play_index(ctx_label, ctx_uri, tracks, idx, ui.ctx.time);
            } else if r.secondary_clicked {
                self.popup(ui.ctx, Menu::track(t.clone(), Some((ctx_label.to_owned(), ctx_uri.to_owned()))));
            }
        }
    }

    // Minimal flat top utility icons, aligned to main's 44px margin and clear of window controls
    fn apple_floating_nav(&mut self, ctx: &mut Context, main: Rect, shown: f32) {
        let nav_rect = rect(main.left() + 38., main.top() + 10., 64., 28.);
        let id_l = Id::new("apple-float-nav");
        let layer_l = ctx.layer(id_l, Order::Bar);
        let mut ui_l = Ui::new(ctx, layer_l, id_l, nav_rect);
        ui_l.opacity = shown;
        self.history_buttons(&mut ui_l, nav_rect);

        // Sit left of the minimize/maximize/close strip (right - 112px) with crisp separation
        let util_rect = rect(main.right() - 186., main.top() + 10., 68., 28.);
        let id_r = Id::new("apple-float-util");
        let layer_r = ctx.layer(id_r, Order::Bar);
        let mut ui_r = Ui::new(ctx, layer_r, id_r, util_rect);
        ui_r.opacity = shown;
        self.pitch_bar_button(&mut ui_r, sub(util_rect, 0., 0., 28., 28.));
        if icon(&mut ui_r, "apple-devices", sub(util_rect, 38., 0., 28., 28.), Icon::Cast, tr("Devices"), self.v.pane == Pane::Connect) {
            self.flip(Pane::Connect);
        }
    }

    // -------------------------------------------------------------------------
    // Flat crisp bottom playback capsule matching media_1798615453206_6076b27b.png
    // -------------------------------------------------------------------------
    fn apple_bottom_pill(&mut self, ctx: &mut Context, a: Rect, shown: f32) {
        let vol_id = apple_vol_popup_id();
        let id = Id::new("apple-bottom-pill");
        let layer = ctx.layer(id, Order::Bar);
        let mut ui = Ui::new(ctx, layer, id, a);
        ui.opacity = shown;
        ui.painter().shadow(a, Corner::Capsule, 14., Color::black(0.32));
        ui.painter().fill(a, Corner::Capsule, PILL_BG.fade(0.95));
        ui.painter().stroke(a, Corner::Capsule, 1., Color::white(0.16));
        self.player_wheel(&mut ui, a);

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
            let (r, hv) = hit(&mut ui, ("apple-ctl", i), br, tip);
            let tint = if active { APPLE_ACCENT } else { Color::hex(0xe8e8ed).lerp(Color::WHITE, hv) };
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

        let mid_l = a.left() + left_w;
        let mid_r = a.right() - right_w;
        let mid_w = (mid_r - mid_l).max(100.);
        if let Some(song) = st.now_playing.as_ref() {
            let track_box = rect(mid_l, a.top() + 5., mid_w, a.height() - 10.);
            let art_r = sub(track_box, 0., (track_box.height() - 34.) * 0.5 - 2., 34., 34.);
            self.now_cover(&mut ui, art_r);

            let more_r = rect(track_box.right() - 24., track_box.center().y - 12., 24., 24.);
            let text_l = art_r.right() + 10.;
            let text_w = (more_r.left() - text_l - 6.).max(40.);
            let hit_r = rect(art_r.left(), track_box.top(), (more_r.left() - art_r.left()).max(40.), track_box.height() - 7.);
            let (cap_r, _) = hit(&mut ui, "apple-pill-track", hit_r, tr("Expand player"));
            let title = item_title(&song.uri, &song.title);
            let artist = song.artists.iter().map(|ar| ar.name.as_str()).collect::<Vec<_>>().join(", ");
            let sub_line = match song.album.as_ref().map(|al| al.name.as_str()).filter(|n| !n.is_empty()) {
                Some(al) if !artist.is_empty() => format!("{artist} — {al}"),
                _ => artist,
            };
            let t_rect = rect(text_l, track_box.top() + 2., text_w, 17.);
            if song.explicit {
                let tw = ui.ctx.measure(title, 12., Weight::Semibold).x.min(text_w - 18.);
                text(&mut ui, rect(t_rect.left(), t_rect.top(), tw + 2., 17.), title, 12., Weight::Semibold, Color::WHITE);
                explicit_badge(&mut ui, rect(t_rect.left() + tw + 4., t_rect.top() + 1., 13., 15.));
            } else {
                text(&mut ui, t_rect, title, 12., Weight::Semibold, Color::WHITE);
            }
            text(&mut ui, rect(text_l, track_box.top() + 18., text_w, 15.), &sub_line, 10.5, Weight::Regular, Color::hex(0xa2a2aa));
            if cap_r.clicked() && !self.v.expanded {
                self.expand_player();
            } else if cap_r.secondary_clicked {
                self.song_menu(ui.ctx);
            }
            if icon(&mut ui, "apple-pill-more", more_r, Icon::Ellipsis, tr("More options"), false) {
                self.song_menu(ui.ctx);
            }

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

        // Right cluster: plain flat icons (blue #58C3EE directly on Lyrics icon when active — ZERO box behind it!)
        let r_step = if w < 540. { 25. } else { 29. };
        let mut rx = a.right() - 16. - 26.;
        let remote = self.remote_target().map(str::to_owned);
        let locked = self.remote_volume_locked();
        let cur_vol = remote
            .as_deref()
            .and_then(|id| self.v.connect_volume.as_ref().filter(|rv| rv.target == id).map(|rv| rv.value))
            .unwrap_or(self.audio.volume);
        let spk_ic = if cur_vol <= 0.001 { Icon::VolumeX } else if cur_vol < 0.5 { Icon::VolumeLow } else { Icon::Volume };
        let vol_btn_rect = Rect::from_center_size(vec2(rx + 13., cy), Vec2::splat(26.));
        let vol_open = ui.ctx.popup_open(vol_id);
        if ui.add_enabled(!locked, |ui| icon(&mut *ui, "apple-vol-btn", vol_btn_rect, spk_ic, tr("Volume"), vol_open)) {
            ui.ctx.toggle_popup(vol_id);
        }

        rx -= r_step;
        if icon(&mut ui, "apple-queue", Rect::from_center_size(vec2(rx + 13., cy), Vec2::splat(26.)), Icon::MusicQueue, tr("Queue"), self.v.pane == Pane::Queue) {
            self.flip(Pane::Queue);
        }

        rx -= r_step;
        let l_rect = Rect::from_center_size(vec2(rx + 13., cy), Vec2::splat(26.));
        let lyrics_on = self.v.lyrics_open || self.v.pane == Pane::Lyrics;
        if icon(&mut ui, "apple-lyrics", l_rect, Icon::Lyrics, tr("Lyrics"), lyrics_on) {
            self.v.lyrics_open = !lyrics_on;
            if !self.v.lyrics_open && self.v.pane == Pane::Lyrics {
                self.v.pane = Pane::None;
            }
        }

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
                .material(Material { tint: Some(Color::hex(0x28282b)), shadow: 0.20, ..Material::REGULAR })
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
