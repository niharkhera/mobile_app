# UI/UX Notes (from course Lecture 4, cross-referenced with our app)

Source: `Lecture/T120M159_4.pdf` ("Designing Software for Mobile Devices"), plus minor bits from Lectures 1/3/6/7.

## Design inspiration used by the professor
- Real-world examples in the deck: Spotify (home/library, now-playing, album view) and Instagram (feed, reels, grid).
- Thumb-zone reachability diagram — place primary actions (upload button) in easy-reach zone, not top corners.
- Button affordance do/don't slide — clear primary/secondary/tertiary button states.

## Responsive design vocabulary to match in writeup/grading
- "Mobile-first": base styles for small screens, then override for larger.
- Breakpoints: 600px (tablet), 1024px (desktop) — map directly to Compose `WindowSizeClass` Compact/Medium/Expanded.
- Minimum 44px tap targets.
- Content prioritization: show only essentials on small screens.
- Device-size chart: phone 4-6", phablet 5.5-7", tablet >7".

## Native vs PWA
- Lecture only has bullet headers, no real content — need outside sources for the theory writeup.

## Other
- iOS HIG vs Android Material Design terminology table — useful since Compose = Material Design.
- Lecture 6: image DPI/scaling, drawable/mipmap resource handling — relevant for app icons/screenshots.
- Lecture 7: Android/iOS data storage security — background context for Room usage.
