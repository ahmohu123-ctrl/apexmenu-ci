# Title screen: what was measured, so nobody redoes the diagnosis

The screen itself builds and renders. The capture is what is unsolved.

## Proven
- The mixin replaces the screen: the log line is `[apex-screen] title screen opened 1920x1080 rows=7 class=com.apex.menu.ApexTitleScreen`
  at guiScale 1 and `960x540 rows=7` at guiScale 2. The class is our subclass, not the vanilla one.
- `render()` runs on the presented frame, every frame: `[apex-render] frame 60/120/240 screen=ApexTitleScreen size=1920x1080`
  climbs continuously at ~60fps.
- The framebuffer grab path works: with `-Dapexmenu.verify` and a marker file in the game directory the screen
  writes its own PNG named with scale, window size and frame index, and the log confirms `guiScale=2 window=1920x1080`.

## Not proven
- Any frame with the menu in it. Every captured PNG is 1920x1080 pure black.

## What was tried, and what each produced
1. `scrot` on the X display: black. `xwininfo -root -tree` on display :99 reports **zero children** -
   the client's window is never mapped, so there is nothing to grab and no key press to deliver.
2. `xdotool key F2` after a window search: no window to send it to.
3. Grab inside `render()`, before the parent painted: captured a frame - the **vanilla panorama**.
   This was before the draw-order fix, and it proves the grab can read content.
4. Grab at the top of the next frame: black (the target has just been cleared).
5. Grab queued on the client thread (`mc.execute`): black.
6. Grab at the end of `render()`, after the menu draws: black.

## Two real bugs found by this work, both fixed
- The screen drew its menu and then let `Screen.render` paint the panorama over all of it. The parent now
  paints first and `renderBackground` is empty.
- `shotTaken` was never set when the grab moved threads, so every frame queued another grab into the same
  filename and they overwrote each other.

## Next hypothesis, not yet tested
The client window is never mapped (zero children in the X tree), which is why the container cannot see any
frame - and why the F2 path that works for the assembled-runtime rows does nothing here. The run that was
in flight when work stopped added **openbox** to the job so the window is managed; that result was not read.
If a window then exists, `scrot -a` or F2 will produce the frame and no in-mod capture is needed at all.
