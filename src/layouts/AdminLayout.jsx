import ProfilePanel from "../components/ProfilePanel";
import Wordmark from "../components/Wordmark";
import React, { useState } from "react";
import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { LayoutDashboard, Users, CalendarClock, LogOut, Menu, X, Package } from "lucide-react";
import { useApp } from "../context/useApp";

export default function AdminLayout() {
  const [open, setOpen] = useState(false);
  const { logout } = useApp();
  const navigate = useNavigate();
  return (
    <div className="app-shell admin-shell">
      <aside id="site-nav" className={`sidebar ${open ? "open" : ""}`}>
        <div className="brand">
          <Wordmark />
          <small>Admin workspace</small>
        </div>
        <button className="close-menu" aria-label="Close navigation" onClick={() => setOpen(false)}>
          <X size={18} />
        </button>
        <nav>
          <NavLink to="/admin" end onClick={() => setOpen(false)}>
            <LayoutDashboard size={19} />
            Dashboard
          </NavLink>
          <NavLink to="/admin/users" onClick={() => setOpen(false)}>
            <Users size={19} />
            Manage Users
          </NavLink>
          <NavLink to="/admin/schedules" onClick={() => setOpen(false)}>
            <CalendarClock size={19} />
            Create Schedules
          </NavLink>
          <NavLink to="/admin/products" onClick={() => setOpen(false)}>
            <Package size={19} />
            Manage Products
          </NavLink>
        </nav>
        <button
          className="logout-link"
          onClick={() => {
            logout();
            navigate("/login");
          }}
        >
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
          <span className="admin-chip">Admin</span>
          <ProfilePanel />
          <button
            className="admin-top-logout"
            onClick={() => {
              logout();
              navigate("/login");
            }}
          >
            <LogOut size={16} />
            Logout
          </button>
        </header>
        <div className="page-content">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
