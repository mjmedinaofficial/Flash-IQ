import { CloudOff } from "lucide-react";
import { useEffect, useState } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { StoreProvider, useStore } from "./data/store";
import { isFirebaseConfigured } from "./firebase";
import { isAdmin } from "./models";
import AdminDeck from "./pages/admin/AdminDeck";
import AdminDecks from "./pages/admin/AdminDecks";
import AdminStudents from "./pages/admin/AdminStudents";
import { Login, SignUp } from "./pages/Auth";
import Onboarding, { onboardingDone } from "./pages/Onboarding";
import Settings from "./pages/Settings";
import Setup from "./pages/Setup";
import Shell from "./pages/Shell";
import Deck from "./pages/student/Deck";
import Home from "./pages/student/Home";
import Quiz from "./pages/student/Quiz";
import Study from "./pages/student/Study";
import { AppIcon, Pill } from "./ui/kit";

export default function App() {
  const [onboarded, setOnboarded] = useState(onboardingDone);
  if (!onboarded) return <Onboarding onFinish={() => setOnboarded(true)} />;
  if (!isFirebaseConfigured) return <Setup />;
  return (
    <StoreProvider>
      <OfflineBanner />
      <Router />
    </StoreProvider>
  );
}

function Router() {
  const { user } = useStore();

  if (user === undefined) {
    return (
      <div className="auth">
        <div className="auth-panel"><AppIcon size={76} /></div>
      </div>
    );
  }

  if (user === null) {
    return (
      <Routes>
        <Route path="/signup" element={<SignUp />} />
        <Route path="*" element={<Login />} />
      </Routes>
    );
  }

  if (isAdmin(user)) {
    return (
      <Routes>
        <Route path="/study/:deckId/:mode" element={<Study />} />
        <Route element={<Shell />}>
          <Route path="/admin" element={<AdminDecks />} />
          <Route path="/admin/deck/:deckId" element={<AdminDeck />} />
          <Route path="/admin/students" element={<AdminStudents />} />
          <Route path="/admin/settings" element={<Settings />} />
        </Route>
        <Route path="*" element={<Navigate to="/admin" replace />} />
      </Routes>
    );
  }

  return (
    <Routes>
      <Route path="/study/:deckId/:mode" element={<Study />} />
      <Route path="/quiz/:deckId" element={<Quiz />} />
      <Route element={<Shell />}>
        <Route path="/" element={<Home />} />
        <Route path="/deck/:deckId" element={<Deck />} />
        <Route path="/settings" element={<Settings />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

function OfflineBanner() {
  const [online, setOnline] = useState(navigator.onLine);
  useEffect(() => {
    const up = () => setOnline(true);
    const down = () => setOnline(false);
    window.addEventListener("online", up);
    window.addEventListener("offline", down);
    return () => {
      window.removeEventListener("online", up);
      window.removeEventListener("offline", down);
    };
  }, []);
  if (online) return null;
  return (
    <div className="offline">
      <Pill color="var(--orange)"><CloudOff size={14} /> Offline · changes will sync later</Pill>
    </div>
  );
}
