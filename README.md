# EvaAi

A streaming AI chat app built with Flask and the Google Gemini API.

## Download Android APK

[![Download APK](https://img.shields.io/badge/Download-EvaAi.apk-6c5ce7?style=for-the-badge&logo=android)](https://github.com/Mahabul29/EvaAi/releases/latest/download/EvaAi.apk)

Direct link: https://github.com/Mahabul29/EvaAi/releases/latest/download/EvaAi.apk

The APK is built automatically by GitHub Actions on every push to `main`. All releases: https://github.com/Mahabul29/EvaAi/releases

The Android app is a lightweight wrapper that opens your deployed EvaAi site. To point it at your site, add a repository **variable** named `EVA_URL` (Settings → Secrets and variables → Actions → Variables), e.g. `https://your-app.koyeb.app`, then re-run the build.

## Setup
1. Get a free key at https://aistudio.google.com/apikey
2. Set environment variables (see `.env.example`):
   - `GEMINI_API_KEY` (required)
   - `GEMINI_MODEL` (optional, default `gemini-2.5-flash`)
   - `SECRET_KEY` (any random string)
3. `pip install -r requirements.txt`
4. `python app.py`

## Deploy (Koyeb / Render)
- Build: `pip install -r requirements.txt`
- Start: `gunicorn app:app --bind 0.0.0.0:$PORT --workers 1 --threads 8 --timeout 120`
- Add the environment variables above in the dashboard.
- Health check path: `/health`
