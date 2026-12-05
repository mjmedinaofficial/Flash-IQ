import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { api, useStore } from "../data/store";
import { friendlyError } from "../models";
import AnimatedBackground from "../ui/AnimatedBackground";
import { AppIcon, Avatar, Field, Section } from "../ui/kit";

export function Login() {
  const { setUser } = useStore();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [status, setStatus] = useState("");
  const [busy, setBusy] = useState(false);

  const signIn = async () => {
    if (!email || !password) return setError("Enter your email and password.");
    if (!email.includes("@")) return setError("Enter a valid email address.");
    setBusy(true);
    setError("");
    setStatus("");
    try {
      setUser(await api.signIn(email, password));
    } catch (e) {
      setError(friendlyError(e));
    } finally {
      setBusy(false);
    }
  };

  const reset = async () => {
    if (!email.includes("@")) return setError("Enter your email address first.");
    setError("");
    try {
      await api.resetPassword(email);
      setStatus(`Reset link sent to ${email.trim()}.`);
    } catch (e) {
      setError(friendlyError(e));
    }
  };

  return (
    <div className="auth">
      <AnimatedBackground />
      <div className="auth-panel">
        <AppIcon size={96} />
        <h1 className="large-title" style={{ marginTop: 18 }}>Flash IQ</h1>
        <p className="subhead secondary" style={{ margin: "4px 0 32px" }}>Study the flashcards your teacher assigns.</p>

        <Section footer={status || undefined} className="glass" style={{ textAlign: "left" }}>
          <Field value={email} onChange={(v) => { setEmail(v); setError(""); }} placeholder="Email" type="email" autoFocus onEnter={signIn} />
          <Field value={password} onChange={(v) => { setPassword(v); setError(""); }} placeholder="Password" type="password" onEnter={signIn} />
        </Section>
        {error && <p className="footnote danger" style={{ marginTop: -12 }}>{error}</p>}

        <button className="btn btn-primary block" onClick={signIn} disabled={busy}>
          {busy ? "Signing In…" : "Sign In"}
        </button>
        <button className="btn-text" style={{ marginTop: 8 }} onClick={reset}>Forgot Password?</button>

        <p className="subhead secondary" style={{ marginTop: 36 }}>
          New student? <Link to="/signup" className="accent" style={{ fontWeight: 600, textDecoration: "none" }}>Create Account</Link>
        </p>
      </div>
    </div>
  );
}

export function SignUp() {
  const { setUser } = useStore();
  const navigate = useNavigate();
  const [username, setUsername] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const register = async () => {
    if (!username || !email || !password) return setError("Fill in every field.");
    if (!email.includes("@")) return setError("Enter a valid email address.");
    if (password.length < 6) return setError("Password must be at least 6 characters.");
    setBusy(true);
    setError("");
    try {
      setUser(await api.signUp(username.trim(), email, password));
      navigate("/");
    } catch (e) {
      setError(friendlyError(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth">
      <AnimatedBackground />
      <div className="auth-panel">
        <Avatar name={username || "?"} size={96} />
        <h1 className="large-title" style={{ marginTop: 18 }}>Create Account</h1>
        <p className="subhead secondary" style={{ margin: "4px 0 32px" }}>Register as a student</p>
        <Section footer="Use at least 6 characters for your password." className="glass" style={{ textAlign: "left" }}>
          <Field label="Username" value={username} onChange={setUsername} placeholder="Your name" autoFocus />
          <Field label="Email" value={email} onChange={setEmail} placeholder="name@school.edu" type="email" />
          <Field label="Password" value={password} onChange={setPassword} placeholder="Required" type="password" onEnter={register} />
        </Section>
        {error && <p className="footnote danger" style={{ marginTop: -12 }}>{error}</p>}
        <button className="btn btn-primary block" onClick={register} disabled={busy}>
          {busy ? "Creating Account…" : "Create Account"}
        </button>
        <p className="subhead secondary" style={{ marginTop: 28 }}>
          Already have an account? <Link to="/" className="accent" style={{ fontWeight: 600, textDecoration: "none" }}>Sign In</Link>
        </p>
      </div>
    </div>
  );
}
