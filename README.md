# Koidio — Pixel-Art Health Connect Koi Pond

**Koidio** is a native Android app (Kotlin + Jetpack Compose + Health Connect) that transforms your live and historical health data into a serene, hand-crafted pixel-art Japanese Zen koi pond.

## Features

- **Unified-Grid 16-Bit Zen Koi Pond**: Every visual element—mossy stone pond rim, glowing Japanese *Tōrō* stone lantern with warm water reflections, overhanging sakura blossoms, trickling bamboo *kakehi* water spout, 3/4 floating lily pads and blooming pink lotuses, silky Bayer-dithered jade-teal water with sunlit god-rays, swaying underwater eelgrass, and 4-frame animated koi sprites—renders onto one crisp integer pixel grid with nearest-neighbor scaling.
- **Health Connect (Live + 30-Day History)**: Reads Steps, Hydration (`fl oz` or `mL`), Calories Consumed, Active Calories Burned, Sleep, Exercise Minutes, and Average Heart Rate on-device via the official Android Health Connect SDK.
- **Interactive Demo Mode**: Included out of the box with simulated 30-day history and live sliders so you can immediately preview every koi state before connecting Health Connect.
- **Per-Metric Koi Customization**:
  - Enable/disable any metric's koi, name each fish, and choose from 10 color palettes and 6 traditional scale patterns (`Solid`, `Kohaku`, `Sanke Calico`, `Tancho`, `Metallic`, `Butterfly Veil`).
  - **Sleep / Wake Point**: Below this threshold (e.g., under `20 fl oz` hydration), the koi rests calmly on the pebbled pond floor with closed eyes and shadowed rising pixel `Z`s.
  - **Thrive Point**: Reaching this threshold (e.g., `100 fl oz` toward a `120 fl oz` goal) surrounds the koi with a luminous golden halo and trailing twinkling pixel stars.
  - **Die Point Rules**: Supports **Overdo Ceiling** (e.g., Calories `≥ 2,500 kcal`), **Under by Deadline** (e.g., Steps `< 3,000` by `3:00 PM`), **Both**, or **Disabled**. Dead fish flop belly-up at the top water surface with bold red pixel `X` eyes.
- **Long-Term Healthy Lifestyle Incentives**:
  - **Koi Evolution**: Multi-day streaks grow each koi from *Koi Fry* → *Young Koi* → *Mature Koi* → *Elder Butterfly Koi* → *Celestial Dragon Koi* (with golden outline & animated whiskers).
  - **Pond Harmony**: Consistent healthy days raise your Pond Level, blooming more lily pads and pink lotus flowers.
  - **30-Day Pond Time Travel**: Tap any past day in the **Growth** tab to see your pond on that date.
- **Material 3 Expressive UI**: Floating pill navigation bar, bouncy spring-physics settings controls, scalloped cookie/clover badges, wavy dividers, and rounded modal sheets.

## Signed Releases & Updates

Every tagged release (`v*`) builds and publishes a persistently signed **`Koidio-vX.Y.Z-signed.apk`** via GitHub Actions (`.github/workflows/release-apk.yml`) with auto-incrementing `versionCode`, allowing seamless in-place updates on Android.
