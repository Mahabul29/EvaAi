# EvaAi

A streaming AI chat app built with Flask and the Google Gemini API.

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
