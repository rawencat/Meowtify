//! Component-variant dispatchers across all 4 desktop layouts:
//! `Spotify`, `TIDAL`, `Apple Music`, and `Liquid Glass`.
use super::*;

impl Desk {
    /// Selects and renders the active window shell layout for the current skin.
    pub(crate) fn shell_variant(&mut self, ctx: &mut Context, g: ImageId, desktop: bool) {
        let all = ctx.screen;
        match css::active_skin() {
            Skin::Tidal => {
                if !desktop {
                    ctx.background().fill(all, 0., Color::hex(0x000000));
                    if let Some((art, dim)) = self.background_picture() {
                        self.art.custom_wallpaper(ctx, &self.jobs, &art, dim);
                    }
                }
                self.tidal_layout(ctx);
            }
            Skin::AppleMusic => {
                if !desktop {
                    if let Some((art, dim)) = self.background_picture() {
                        ctx.background().fill(all, 0., Color::hex(0x0d0d0f));
                        self.art.custom_wallpaper(ctx, &self.jobs, &art, dim);
                    } else if self.extra.apple_artwork_tint {
                        let base = self.cover_color(self.audio.now_playing.as_ref().map(|t| (&t.art, t.color)));
                        let (h, s, _) = base.to_hsv();
                        let top = Color::from_hsv(h, (s * 0.58).clamp(0.16, 0.52), 0.25);
                        let bottom = Color::from_hsv(h, (s * 0.54).clamp(0.12, 0.44), 0.12);
                        let glow = Color::from_hsv(h, (s * 0.65).clamp(0.20, 0.60), 0.36).fade(0.24);
                        ctx.background().gradient(all, 0., top, bottom, vec2(0.15, 1.));
                        if self.extra.graphics != Graphics::Off {
                            ctx.background().image(
                                Rect::from_center_size(
                                    vec2(all.width() * 0.62, all.height() * 0.22),
                                    vec2(all.width() * 1.45, all.height() * 1.3),
                                ),
                                0.,
                                g,
                                UV,
                                glow,
                            );
                        }
                    } else {
                        ctx.background().fill(all, 0., Color::hex(0x1f1f1f));
                    }
                }
                self.apple_music_layout(ctx);
            }
            Skin::Spotify => {
                if !desktop {
                    ctx.background().fill(all, 0., css::active().bg_top.unwrap_or(Color::BLACK));
                    if let Some((art, dim)) = self.background_picture() {
                        self.art.custom_wallpaper(ctx, &self.jobs, &art, dim);
                    } else if self.cover_backdrop() {
                        self.backdrop(ctx, g);
                    }
                }
                self.spotify_layout(ctx);
            }
            Skin::Glass => {
                if desktop {
                    // Already painted by compositor.
                } else if let Some((art, dim)) = self.background_picture() {
                    ctx.background().fill(all, 0., css::active().bg_top.unwrap_or(Color::hex(0x141419)));
                    if !self.art.custom_wallpaper(ctx, &self.jobs, &art, dim) && self.extra.graphics != Graphics::Off {
                        self.backdrop(ctx, g);
                    }
                } else if css::active().bg_bottom.is_some() && themes::is_own(&self.extra.theme) && self.extra.graphics == Graphics::Off {
                    let theme = css::active();
                    ctx.background().gradient(all, 0., theme.bg_top.unwrap_or(Color::BLACK), theme.bg_bottom.unwrap_or(Color::BLACK), vec2(0.25, 1.));
                } else if self.extra.graphics == Graphics::Off {
                    ctx.background().fill(all, 0., css::active().bg_top.unwrap_or(Color::hex(0x141419)));
                } else {
                    self.backdrop(ctx, g);
                }
                self.layout(ctx);
            }
        }
    }
}

/// Brand mark rendered in sidebars and headers for the active theme.
pub(crate) fn brand_mark(ui: &mut Ui, a: Rect, skin: Skin) {
    let mut p = ui.painter();
    match skin {
        Skin::Tidal => {
            p.icon(a.center(), a.width().min(a.height()) * 0.92, Icon::TidalLogo, Color::WHITE);
        }
        Skin::AppleMusic => {
            p.fill(a, a.width() * 0.24, Color::hex(0xfa2d48));
            p.icon(a.center(), a.width() * 0.72, Icon::AppleMusicLogo, Color::WHITE);
        }
        Skin::Spotify => {
            p.fill(a, Corner::Capsule, Color::hex(0x1ed760));
            p.icon(a.center(), a.width().min(a.height()) * 0.96, Icon::SpotifyWaves, Color::hex(0x0b0b0c));
        }
        Skin::Glass => {
            p.fill(a, Corner::Capsule, accent_color().fade(0.28));
            p.stroke(a, Corner::Capsule, 1., Color::white(0.45));
            p.icon(a.center(), a.width() * 0.56, Icon::Sparkles, Color::WHITE);
        }
    }
}
