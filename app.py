import os
import uuid
from flask import Flask, Response, jsonify, render_template, request, session, stream_with_context
from dotenv import load_dotenv
from google import genai
from google.genai import types

load_dotenv()

app = Flask(__name__)
app.secret_key = os.environ.get("SECRET_KEY", "eva-ai-dev-secret")

API_KEY = os.environ.get("GEMINI_API_KEY", "")
MODEL = os.environ.get("GEMINI_MODEL", "gemini-3.5-flash-lite")
SYSTEM_PROMPT = (
    "You are EvaAi, a friendly and helpful AI assistant. "
    "Give clear, concise answers and use markdown when it helps."
)

client = genai.Client(api_key=API_KEY) if API_KEY else None

# In-memory chat history per browser session: {sid: [Content, ...]}
HISTORY = {}
MAX_TURNS = 40


def get_sid():
    if "sid" not in session:
        session["sid"] = uuid.uuid4().hex
    return session["sid"]


@app.route("/")
def index():
    get_sid()
    return render_template("index.html", model=MODEL)


@app.route("/health")
def health():
    return jsonify(status="ok")


@app.route("/api/chat", methods=["POST"])
def chat():
    if client is None:
        return jsonify(error="GEMINI_API_KEY is not set on the server."), 500

    data = request.get_json(silent=True) or {}
    message = (data.get("message") or "").strip()
    if not message:
        return jsonify(error="Empty message."), 400

    sid = get_sid()
    history = HISTORY.setdefault(sid, [])
    history.append(types.Content(role="user", parts=[types.Part(text=message)]))
    contents = history[-MAX_TURNS:]

    def generate():
        full = ""
        try:
            stream = client.models.generate_content_stream(
                model=MODEL,
                contents=contents,
                config=types.GenerateContentConfig(system_instruction=SYSTEM_PROMPT),
            )
            for chunk in stream:
                if chunk.text:
                    full += chunk.text
                    yield chunk.text
            history.append(types.Content(role="model", parts=[types.Part(text=full)]))
        except Exception as e:
            history.pop()  # drop the unanswered user turn
            yield f"\n\n[Error: {e}]"

    return Response(stream_with_context(generate()), mimetype="text/plain")


@app.route("/api/clear", methods=["POST"])
def clear():
    HISTORY.pop(get_sid(), None)
    return jsonify(ok=True)


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=int(os.environ.get("PORT", 8000)), debug=False)
