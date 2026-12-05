import { Layers, LayoutGrid, Pin, Settings as Gear, Users } from "lucide-react";
import { NavLink, Outlet, useLocation } from "react-router-dom";
import { useProgress } from "../data/progress";
import { useStore, useStudents } from "../data/store";
import { cardsFor, isAdmin } from "../models";
import { AppIcon, Avatar, DeckIcon } from "../ui/kit";

/** macOS / iPadOS-style sidebar with the deck list, and the routed page on the right. */
export default function Shell() {
  const { user, subjects, flashcards } = useStore();
  const students = useStudents();
  const progress = useProgress(user?.id);
  const admin = isAdmin(user);
  const location = useLocation();

  const myCards = cardsFor(user ?? null, flashcards);
  const decks = subjects
    .filter((s) => admin || myCards.some((c) => c.subjectId === s.id))
    .sort((a, b) => Number(progress.pinnedDecks.includes(b.id)) - Number(progress.pinnedDecks.includes(a.id)));

  const link = (to: string, Icon: typeof Layers, label: string, count?: number, end = true) => (
    <NavLink to={to} end={end} className={({ isActive }) => "side-item" + (isActive ? " active" : "")}>
      <span className="side-icon"><Icon size={18} /></span>
      {label}
      {count !== undefined && <span className="side-count">{count}</span>}
    </NavLink>
  );

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <AppIcon size={32} />
          <span className="headline">Flash IQ</span>
        </div>
        <div className="sidebar-scroll">
          {admin ? (
            <>
              {link("/admin", LayoutGrid, "Decks", subjects.length)}
              {link("/admin/students", Users, "Students", students.length)}
            </>
          ) : (
            link("/", Layers, "Study")
          )}

          {decks.length > 0 && <div className="sidebar-heading">{admin ? "All Decks" : "My Decks"}</div>}
          {decks.map((d) => {
            const to = admin ? `/admin/deck/${d.id}` : `/deck/${d.id}`;
            const active = location.pathname === to;
            const count = myCards.filter((c) => c.subjectId === d.id).length;
            return (
              <NavLink key={d.id} to={to} className={"side-item" + (active ? " active" : "")}>
                <DeckIcon subject={d} size={22} />
                <span className="clamp1" style={{ flex: 1 }}>{d.title}</span>
                {!admin && progress.pinnedDecks.includes(d.id) && <Pin size={13} className="side-count" />}
                <span className="side-count" style={{ marginLeft: 0 }}>{count}</span>
              </NavLink>
            );
          })}
        </div>
        <div className="sidebar-footer">
          <NavLink to={admin ? "/admin/settings" : "/settings"} className={({ isActive }) => "side-item" + (isActive ? " active" : "")}>
            <Avatar name={user?.username ?? "?"} size={26} />
            <span className="clamp1" style={{ flex: 1 }}>{user?.username}</span>
            <Gear size={16} className="side-count" />
          </NavLink>
        </div>
      </aside>
      <main className="main" key={location.pathname}>
        <Outlet />
      </main>
    </div>
  );
}
