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

## The openbox run: the hypothesis is dead, and it exposed the real one
Run 50898319122 added **openbox** to the job, on the theory that an unmanaged window was why the X tree
came back empty. It changed nothing: the tree at capture time still lists only Openbox's own 1x1 popups,
`window for keys: none`, and the frame is the display again.

What that run did expose is a measurement fault in the job itself. Its own output shows
`(the marker was not in the log; the frame is the record)`, and the elapsed time from launching
`gradle runClient` to the window-tree dump is **217s**, which is exactly the job's 180s wait loop plus
its two sleeps. So the job never saw `[apex-screen] title screen opened` - it screenshotted an empty
display because the client had not got that far yet. A cold `gradle runClient` on this tree also has to
compile and resolve Minecraft first, and in the hot-load run next door a `:compileJava` alone took 46s
and still failed on registry throttling. The 180s budget is shorter than the client's own start-up.

That is consistent with every "black PNG" here: a frame of a display with no client on it looks exactly
like a client that draws black.

## The measurement fix, not yet run
1. Upload the client's own log (`/tmp/client-<label>.log`) as an artifact **always**. It was thrown away
   on every attempt so far, so six runs of "black" have no client-side evidence behind them at all.
2. Gate on the marker `[apex-screen] title screen opened` with a budget longer than a cold build plus
   client start (the hot-load job now uses 20 minutes), instead of a fixed 180s, and fail the job when
   the marker never appears rather than falling through to a screenshot of an empty display.
3. Only then does the openbox-vs-no-window question mean anything.

Parked here on instruction while hot-load and the profiles screen take priority. The code is left as it
is; nothing reverted.
