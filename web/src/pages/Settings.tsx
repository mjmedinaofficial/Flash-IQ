import { Check, Flag, LogOut, Smartphone } from "lucide-react";
import { useState } from "react";
import { progressStore, useProgress } from "../data/progress";
import { api, useStore, useStudents } from "../data/store";
import { isAdmin } from "../models";
import { ACCENTS, TEXT_SCALES, useSettings, type ThemeMode } from "../theme";
import { Alert, Avatar, Page, Row, Section, Segmented } from "../ui/kit";

const GOALS = [10, 20, 30, 50];

export default function Settings() {
  const { user, subjects, flashcards, groups } = useStore();
  const students = useStudents();
  const settings = useSettings();
  const p = useProgress(user?.id);
  const [confirmSignOut, setConfirmSignOut] = useState(false);
  const admin = isAdmin(user);

  return (
    <Page title="Settings">
      <Section>
        <div className="row" style={{ padding: 16 }}>
          <Avatar name={user?.username ?? "?"} size={62} />
          <div className="row-main">
            <div className="title3">{user?.username}</div>
            <div className="subhead secondary">{user?.email}</div>
            <div className="footnote secondary">{admin ? "Administrator" : "Student"}</div>
          </div>
        </div>
      </Section>

      {admin && (
        <Section header="Overview">
          <Row title="Decks" value={subjects.length} />
          <Row title="Cards" value={flashcards.length} />
          <Row title="Students" value={students.length} />
          <Row title="Groups" value={groups.length} />
        </Section>
      )}

      {!admin && user && (
        <Section header="Daily Goal" footer="Cards to answer each day. Your streak grows on days you study.">
          <div className="row">
            <Flag size={20} style={{ color: "var(--orange)" }} />
            <div style={{ flex: 1 }}>
              <Segmented options={GOALS.map(String)} selected={Math.max(0, GOALS.indexOf(p.dailyGoal))}
                onSelect={(i) => progressStore.setGoal(user.id, GOALS[i])} />
            </div>
          </div>
        </Section>
      )}

      <Section header="Appearance">
        <div style={{ display: "flex", justifyContent: "space-evenly", padding: "20px 0" }}>
          {(["SYSTEM", "LIGHT", "DARK"] as ThemeMode[]).map((mode) => (
            <button key={mode} onClick={() => settings.setMode(mode)} style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 10 }}>
              <span className={"phone" + (settings.mode === mode ? " on" : "")}>
                {(mode === "SYSTEM" ? ["#F2F2F7", "#000000"] : [mode === "LIGHT" ? "#F2F2F7" : "#000000"]).map((bg) => (
                  <div key={bg} style={{ background: bg }}>
                    <i style={{ width: 26, height: 6, background: "#8E8E93", borderRadius: 3 }} />
                    {[0, 1, 2].map((n) => <i key={n} style={{ background: bg === "#000000" ? "#1C1C1E" : "#fff" }} />)}
                    <i style={{ width: 18, height: 6, background: "var(--accent)", borderRadius: 3 }} />
                  </div>
                ))}
              </span>
              <span className="subhead" style={{ fontWeight: 500 }}>{mode === "SYSTEM" ? "Automatic" : mode === "LIGHT" ? "Light" : "Dark"}</span>
              <span className={"check-circle" + (settings.mode === mode ? " on" : "")}>{settings.mode === mode && <Check size={15} strokeWidth={3} />}</span>
            </button>
          ))}
        </div>
        <div className="row" style={{ flexDirection: "column", alignItems: "stretch", gap: 12 }}>
          <span>Accent Color</span>
          <div style={{ display: "flex", gap: 14, flexWrap: "wrap" }}>
            {ACCENTS.map(([name, light, dark], i) => (
              <button key={name} title={name} className={"color-dot" + (settings.accent === i ? " on" : "")}
                style={{ background: settings.dark ? dark : light, ["--dot" as string]: settings.dark ? dark : light }}
                onClick={() => settings.setAccent(i)}>
                {settings.accent === i && <Check size={16} strokeWidth={3} />}
              </button>
            ))}
          </div>
        </div>
        <div className="row" style={{ flexDirection: "column", alignItems: "stretch", gap: 12 }}>
          <div style={{ display: "flex", alignItems: "baseline" }}>
            <span style={{ flex: 1 }}>Text Size</span>
            <span className="secondary" style={{ fontSize: 13 }}>A</span>&nbsp;<span className="secondary" style={{ fontSize: 20 }}>A</span>
          </div>
          <Segmented options={["Small", "Default", "Large", "Larger"]}
            selected={Math.max(0, TEXT_SCALES.indexOf(settings.textScale))}
            onSelect={(i) => settings.setTextScale(TEXT_SCALES[i])} />
        </div>
      </Section>

      {!admin && (
        <Section footer="Install the Android app to get the home-screen widget and daily study reminders. Progress syncs between both.">
          <Row title="Also on Android" badge={Smartphone} badgeColor="var(--indigo)" />
        </Section>
      )}

      <Section>
        <Row title="Sign Out" badge={LogOut} badgeColor="var(--red)" danger onClick={() => setConfirmSignOut(true)} />
      </Section>
      <p className="footnote tertiary center">Flash IQ for Web · Version 2.0</p>

      {confirmSignOut && (
        <Alert title="Sign Out?" message="You’ll need your email and password to sign back in."
          confirmText="Sign Out" destructive onConfirm={() => api.signOut()} onClose={() => setConfirmSignOut(false)} />
      )}
    </Page>
  );
}
