import ProfilePanel from "../components/ProfilePanel";
import Wordmark from "../components/Wordmark";
import React, { useState } from "react";
import { NavLink, Outlet, useNavigate } from "react-router-dom";
import {
  Home,
  Recycle,
  MapPin,
  Trophy,
  ShoppingBag,
  ShoppingCart,
  Menu,
  X,
  LogOut,
} from "lucide-react";
import { useApp } from "../context/useApp";
import NotificationDropdown from "../components/NotificationDropdown";

const links = [
  ["/", "Home", Home],
  ["/pickup", "Pickup", Recycle],
  ["/schedule", "Schedule", MapPin],
  ["/tracking", "Tracking", MapPin],
  ["/rewards", "History & Rewards", Trophy],
  ["/shopping", "Shopping", ShoppingBag],
  ["/cart", "Cart", ShoppingCart],
];

export default function UserLayout() {
  const [open, setOpen] = useState(false);
  const { user, logout, cart } = useApp();
  const navigate = useNavigate();
  const doLogout = () => {
    logout();
    navigate("/login");
  };

  return (
    <div className="app-shell">
      <aside id="site-nav" className={`sidebar ${open ? "open" : ""}`}>
        <div className="brand">
          <Wordmark />
          <small>Recycle. Reward. Repeat.</small>
        </div>
        <button className="close-menu" aria-label="Close navigation" onClick={() => setOpen(false)}>
          <X size={18} />
        </button>
        <nav>
          {links.map(([to, label, Icon]) => (
            <NavLink key={to} to={to} end={to === "/"} onClick={() => setOpen(false)}>
              <Icon size={19} />
              <span>{label}</span>
              {to === "/cart" && cart.length > 0 && (
                <span className="cart-count">
                  {cart.reduce((count, item) => count + item.quantity, 0)}
                </span>
              )}
            </NavLink>
          ))}
        </nav>
        <button className="logout-link" onClick={doLogout}>
          <LogOut size={19} />
          Logout
        </button>
      </aside>
      {open && <div className="mobile-overlay" onClick={() => setOpen(false)} />}
      <main className="main-area">
        <header className="topbar">
          <button
            aria-label="Open navigation"
            aria-controls="site-nav"
            aria-expanded={open}
            className="mobile-menu"
            onClick={() => setOpen(true)}
          >
            <Menu />
          </button>
          <span className="mobile-brand">
            <Wordmark compact />
          </span>
          <div className="topbar-spacer" />
          <NotificationDropdown />
          <NavLink to="/rewards" className="wallet-pill" aria-label="View reward balance">
            ♻ <span>{user?.points || 0} pts</span>
          </NavLink>
          <ProfilePanel />
        </header>
        <div className="page-content">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
