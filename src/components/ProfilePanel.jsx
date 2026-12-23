import { useRef, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import {
  X,
  Pencil,
  Check,
  ChevronRight,
  Mail,
  Phone,
  CalendarDays,
  Wallet,
  Recycle,
  ChevronDown,
} from "lucide-react";
import { useApp } from "../context/useApp";

function initials(name) {
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((word) => word[0])
    .join("")
    .toUpperCase();
}

function ProfileBody({ user, close }) {
  const { updateProfile } = useApp();
  const [edit, setEdit] = useState(false);
  const [busy, setBusy] = useState(false);
  const [feedback, setFeedback] = useState("");
  const [error, setError] = useState("");
  const [email, setEmail] = useState(user.email);
  const admin = user.role === "admin";
  const changed = !admin && email.trim().toLowerCase() !== user.email.toLowerCase();
  const joined = new Date(user.createdAt);
  async function save(event) {
    event.preventDefault();
    if (busy) return;
    const values = Object.fromEntries(new FormData(event.currentTarget));
    if (!values.name.trim()) return setError("Enter your name.");
    setBusy(true);
    setError("");
    try {
      await updateProfile(values);
      setEdit(false);
      setFeedback("Profile updated.");
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <>
      <header className="profile-head">
        <h2 id="profile-title">{edit ? "Edit profile" : "My profile"}</h2>
        <button className="icon-btn" aria-label="Close profile" onClick={close}>
          <X size={21} />
        </button>
      </header>
      <div className="profile-summary">
        <span className="profile-monogram">{initials(user.name)}</span>
        <h3>{user.name}</h3>
        <small>{admin ? "Administrator" : "RePlast member"}</small>
      </div>
      {edit ? (
        <form className="profile-edit" onSubmit={save}>
          <label>
            Full name
            <input
              name="name"
              autoComplete="name"
              defaultValue={user.name}
              required
              maxLength={120}
            />
          </label>
          <label>
            Email
            <input
              type={admin ? "text" : "email"}
              name="email"
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              maxLength={190}
              required
              disabled={admin}
            />
          </label>
          {admin && <small>The administrator email is set in the server configuration.</small>}
          {changed && (
            <label>
              Current password
              <input
                type="password"
                name="currentPassword"
                autoComplete="current-password"
                required
              />
              <small>Confirm your password to change your sign-in email.</small>
            </label>
          )}
          <label>
            Phone
            <input
              type="tel"
              name="phone"
              autoComplete="tel"
              defaultValue={user.phone || ""}
              maxLength={40}
              placeholder="Add a phone number"
            />
          </label>
          {error && (
            <div role="alert" className="alert error">
              {error}
            </div>
          )}
          <div className="profile-actions">
            <button
              className="btn btn-secondary"
              disabled={busy}
              type="button"
              onClick={() => {
                setEdit(false);
                setError("");
              }}
            >
              Cancel
            </button>
            <button className="btn btn-primary" disabled={busy}>
              <Check size={17} />
              {busy ? "Saving…" : "Save changes"}
            </button>
          </div>
        </form>
      ) : (
        <>
          {feedback && (
            <p className="profile-saved" role="status">
              <Check size={16} />
              {feedback}
            </p>
          )}
          <dl className="profile-info">
            <div>
              <dt>
                <Mail />
                Email
              </dt>
              <dd>{user.email}</dd>
            </div>
            <div>
              <dt>
                <Phone />
                Phone
              </dt>
              <dd>{user.phone || "Not added"}</dd>
            </div>
            {user.createdAt && Number.isFinite(joined.getTime()) && (
              <div>
                <dt>
                  <CalendarDays />
                  Member since
                </dt>
                <dd>
                  {joined.toLocaleDateString("en-IN", {
                    day: "numeric",
                    month: "long",
                    year: "numeric",
                  })}
                </dd>
              </div>
            )}
          </dl>
          <button
            className="btn btn-primary full"
            onClick={() => {
              setEmail(user.email);
              setFeedback("");
              setEdit(true);
            }}
          >
            <Pencil size={16} />
            Edit profile
          </button>
          {!admin && (
            <div className="profile-links">
              <Link to="/rewards" onClick={close}>
                <Wallet />
                Eco Wallet<strong>{user.points} pts</strong>
                <ChevronRight />
              </Link>
              <Link to="/tracking" onClick={close}>
                <Recycle />
                Track pickups
                <ChevronRight />
              </Link>
            </div>
          )}
        </>
      )}
    </>
  );
}

function ProfileControl() {
  const { user } = useApp();
  const panel = useRef(null);
  const [visible, setVisible] = useState(false);
  const close = () => panel.current?.close();
  return (
    <>
      <button
        className="profile-trigger"
        aria-label={"Open profile for " + user.name}
        aria-haspopup="dialog"
        aria-expanded={visible}
        onClick={() => {
          setVisible(true);
          panel.current.showModal();
        }}
      >
        <span className="avatar">{initials(user.name)}</span>
        <span className="profile-first">{user.name.trim().split(/\s+/)[0]}</span>
        <ChevronDown size={15} />
      </button>
      <dialog
        ref={panel}
        className="profile-panel"
        aria-labelledby="profile-title"
        onClose={() => setVisible(false)}
        onClick={(event) => {
          if (event.target === event.currentTarget) close();
        }}
      >
        <section>{visible && <ProfileBody user={user} close={close} />}</section>
      </dialog>
    </>
  );
}

export default function ProfilePanel() {
  const { key } = useLocation();
  return <ProfileControl key={key} />;
}
