// @name Skip short songs
// @description Goes on to the next song when one is shorter than you like.
// @icon SkipForward
// @category Playback
// @permission none
// @version 1.0
// @author Meowtify

Meowtify.settings.define([
    { id: "seconds", type: "number", label: "Shortest song, in seconds", min: 10, max: 180, step: 10, default: 60 },
]);

Meowtify.Player.addEventListener("songchange", () => {
    const song = Meowtify.Player.data?.item;
    const length = Meowtify.Player.getDuration();
    if (!song || !length || length >= Meowtify.settings.get("seconds") * 1000) return;
    Meowtify.Player.next();
    Meowtify.showNotification(`Skipped ${song.name}`);
});
