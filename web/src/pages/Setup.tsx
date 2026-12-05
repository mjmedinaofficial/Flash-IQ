import { AppIcon } from "../ui/kit";

/** Shown until web/.env.local contains the Firebase web config. */
export default function Setup() {
  return (
    <div className="auth">
      <div className="auth-panel" style={{ width: "min(560px, calc(100% - 40px))", textAlign: "left" }}>
        <div className="center"><AppIcon size={76} /></div>
        <h1 className="title1 center" style={{ margin: "18px 0 8px" }}>Connect Firebase</h1>
        <p className="secondary center">The web app needs your Firebase project&rsquo;s <b>web</b> configuration.</p>
        <div className="card" style={{ marginTop: 20, lineHeight: 1.6 }}>
          <ol style={{ margin: 0, paddingLeft: 20 }}>
            <li>Open the Firebase console → project <b>flash-iq</b> → ⚙ Project settings.</li>
            <li>Under <b>Your apps</b>, click <b>Add app → Web</b> (&lt;/&gt;), name it “Flash IQ Web”, and register it.</li>
            <li>Copy <code>apiKey</code> and <code>appId</code> from the config it shows.</li>
            <li>Paste them into <code>web/.env.local</code> as <code>VITE_FIREBASE_API_KEY</code> and <code>VITE_FIREBASE_APP_ID</code>.</li>
            <li>Stop and restart <code>npm run dev</code>.</li>
          </ol>
        </div>
      </div>
    </div>
  );
}
