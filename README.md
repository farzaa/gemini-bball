# Basketball AI Coach

An Android app that uses AI to track your basketball shots and help improve your form.

Based on the viral demo from [this tweet](https://x.com/FarzaTV/status/1928484483076087922).

## Screenshots

<p align="center">
  <img src="screenshots/home.png" width="250" alt="Home Screen"/>
  <img src="screenshots/recording.png" width="250" alt="Recording Session"/>
  <img src="screenshots/history.png" width="250" alt="Session History"/>
</p>

## Features

- **Real-time shot detection** - Uses camera to detect basketball shots
- **AI-powered form analysis** - Get feedback on your shooting form using Gemini AI
- **Personalized coaching feedback** - Receive tips to improve your technique
- **Shot charts and analytics** - Track made vs missed shots with accuracy percentages
- **Session history tracking** - Review past practice sessions
- **Video upload support** - Upload existing videos for AI analysis

## Setup

### Prerequisites

- Android Studio
- Android device or emulator
- Gemini API key

### Configuration

1. Get a Gemini API key from [Google AI Studio](https://makersuite.google.com/app/apikey)

2. Add your API key to `app/src/main/res/values/strings.xml`:
   ```xml
   <string name="gemini_api_key">YOUR_API_KEY_HERE</string>
   ```

3. Build and run the app

## How It Works

The app captures video frames and sends them to Google's Gemini AI for analysis. The AI detects basketball shots and provides:
- Shot detection (made/missed)
- Form analysis
- Coaching tips

See `ball.json` for the prompt configuration that powers the AI analysis.

## Original Demo

The original Python demo (`ball.py`) uses OpenCV for visualization. To make this a real-time product:

1. Smartly send frames to Gemini (Gemini Video can only handle 1 FPS)
2. Use Gemini API to return content
3. Render the results

## License

MIT
