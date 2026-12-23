import Wordmark from "../../components/Wordmark";
import React, { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Eye, EyeOff } from "lucide-react";
import { useApp } from "../../context/useApp";

export default function Login() {
  const { login } = useApp();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [show, setShow] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError("");
    const r = await login(email, password);
    setBusy(false);
    if (!r.ok) setError(r.message);
    else navigate(r.user.role === "admin" ? "/admin" : "/");
  };
  return (
    <div className="auth-page">
      <div className="auth-visual">
        <h2>TURN PLASTIC WASTE INTO POSITIVE CHANGE.</h2>
        <p>Recycle responsibly, earn rewards, and track your environmental impact.</p>
        <div className="eco-orbit" aria-hidden="true">♻️</div>
      </div>
      <div className="auth-card-wrap">
        <form className="auth-card" onSubmit={submit}>
          <h1 className="auth-identity">
            <Wordmark />
          </h1>
          <h2>WELCOME BACK</h2>
          <p className="muted">Sign in to track pickups and rewards.</p>
          {error && (
            <div role="alert" className="alert error">
              {error}
            </div>
          )}
          <label>
            Email
            <input
              autoComplete="username"
              inputMode="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
              required
            />
          </label>
          <label>
            Password
            <div className="password-field">
              <input
                autoComplete="current-password"
                type={show ? "text" : "password"}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                required
              />
              <button
                aria-label={show ? "Hide password" : "Show password"}
                type="button"
                onClick={() => setShow(!show)}
              >
                {show ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </div>
          </label>
          <button className="btn btn-primary full" disabled={busy}>
            {busy ? "Signing in..." : "Login"}
          </button>
          <p className="auth-bottom">
            New to RePlast? <Link to="/signup">Create an account</Link>
          </p>
        </form>
      </div>
    </div>
  );
}
