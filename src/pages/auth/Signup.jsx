import Wordmark from "../../components/Wordmark";
import React, { useState } from "react";
import { Link, useNavigate } from "react-router-dom";

import { useApp } from "../../context/useApp";

export default function Signup() {
  const { signup } = useApp();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: "", email: "", phone: "", password: "", confirm: "" });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const update = (e) => setForm({ ...form, [e.target.name]: e.target.value });
  const submit = async (e) => {
    e.preventDefault();
    if (form.password !== form.confirm) {
      setError("Passwords do not match.");
      return;
    }
    setBusy(true);
    setError("");
    const r = await signup(form);
    setBusy(false);
    if (!r.ok) setError(r.message);
    else navigate("/");
  };
  return (
    <div className="auth-page">
      <div className="auth-visual">
        <h2>Start your greener journey.</h2>
        <p>Every bottle, container and wrapper you recycle can create measurable impact.</p>
        <div className="eco-orbit" aria-hidden="true">🌱</div>
      </div>
      <div className="auth-card-wrap">
        <form className="auth-card" onSubmit={submit}>
          <h1 className="auth-identity">
            <Wordmark />
          </h1>
          <h2>Create account</h2>
          <p className="muted">Join the RePlast community.</p>
          {error && (
            <div role="alert" className="alert error">
              {error}
            </div>
          )}
          <label>
            Full name
            <input name="name" value={form.name} onChange={update} required />
          </label>
          <label>
            Email
            <input type="email" name="email" value={form.email} onChange={update} required />
          </label>
          <label>
            Phone
            <input type="tel" name="phone" value={form.phone} onChange={update} required />
          </label>
          <div className="two-col">
            <label>
              Password
              <input
                type="password"
                name="password"
                minLength="8"
                value={form.password}
                onChange={update}
                required
              />
            </label>
            <label>
              Confirm
              <input
                type="password"
                name="confirm"
                value={form.confirm}
                onChange={update}
                required
              />
            </label>
          </div>
          <button className="btn btn-primary full" disabled={busy}>
            {busy ? "Creating account..." : "Create Account"}
          </button>
          <p className="auth-bottom">
            Already registered? <Link to="/login">Sign in</Link>
          </p>
        </form>
      </div>
    </div>
  );
}
