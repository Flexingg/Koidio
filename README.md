# Koidio — Health Connect Koi Pond

**Koidio** is a native Android app (Kotlin + Jetpack Compose + Health Connect) that turns your live and historical health metrics into a living, customizable koi pond.

## Features

- **Health Connect (Live + 30-Day History)**: Reads Steps, Hydration (`fl oz` or `mL`), Calories Consumed, Active Calories Burned, Sleep, Exercise Minutes, and Average Heart Rate on-device via the official Android Health Connect SDK (`androidx.health.connect:connect-client`).
- **Interactive Demo Mode**: Included out of the box with simulated 30-day history and live metric sliders so you can immediately preview sleeping, swimming, thriving, and fainted koi before connecting Health Connect.
- **Per-Metric Koi Customization**:
  - Enable/disable any metric's fish, give each koi a custom name, choose from 10 koi color palettes and 6 scale patterns (`Solid`, `Kohaku`, `Sanke Calico`, `Tancho`, `Metallic`, `Butterfly Veil`).
  - **Sleep / Wake Point**: Below this threshold (e.g., under `20 fl oz` hydration), the koi settles at the bottom of the pond with closed eyes and rising sleep bubbles.
  - **Thrive Point**: Reaching this threshold (e.g., `100 fl oz` toward a `120 fl oz` goal) makes the koi glow with a radiant aura and trailing sparkles.
  - **Die Point Rules**: Supports **Overdo Ceiling** (e.g., Calories `≥ 2,500 kcal`), **Under by Deadline** (e.g., Steps `< 3,000` by `3:00 PM`), **Both**, or **Disabled**. Fainted fish flop upside down with red X eyes and float to the top of the pond.
- **Long-Term Healthy Lifestyle Incentives**:
  - **Koi Evolution**: Multi-day healthy streaks grow each fish through 5 maturity stages (*Koi Fry* → *Young Koi* → *Mature Koi* → *Elder Butterfly Koi* → *Celestial Dragon Koi*).
  - **Pond Harmony Ecosystem**: Consistent healthy days raise your Pond Level, unlocking more lily pads, blooming lotus flowers, and clearer water.
  - **30-Day Pond Time Travel**: Scrub or tap any past day in the **Growth** tab to view your pond as it looked on that date.
  - **5 Pond Themes**: *Zen Garden*, *Sakura Spring*, *Twilight Lantern*, *Midnight Biolume*, and *Jade Bamboo*.

## Building & Testing

```bash
gradle testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
