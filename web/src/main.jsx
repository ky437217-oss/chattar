import React, { useEffect, useMemo, useState } from "react";
import { createRoot } from "react-dom/client";
import { onAuthStateChanged, signInWithPopup, signOut } from "firebase/auth";
import { addDoc, collection, doc, getDoc, onSnapshot, orderBy, query, serverTimestamp, setDoc, updateDoc, where } from "firebase/firestore";
import { ArrowUpRight, Check, CircleUserRound, MessageCircle, Send, ShieldCheck, Sparkles } from "lucide-react";
import { auth, db, firebaseConfigured, googleProvider, missing } from "./firebase";
import "./style.css";

function App() {
  const [user, setUser] = useState(null);
  const [conversations, setConversations] = useState([]);
  const [activeId, setActiveId] = useState("");
  const [messages, setMessages] = useState([]);
  const [draft, setDraft] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!auth) return;
    return onAuthStateChanged(auth, setUser);
  }, []);

  useEffect(() => {
    if (!user || !db) return;
    const profileRef = doc(db, "users", user.uid);
    const directoryRef = doc(db, "directory", user.uid);
    const name = user.displayName || user.email?.split("@")[0] || "Chattar User";
    const syncProfile = async () => {
      try {
        const [profileSnap, directorySnap] = await Promise.all([getDoc(profileRef), getDoc(directoryRef)]);
        const profileFields = {
          userId: user.uid, displayName: name, email: user.email || "",
          photoUrl: user.photoURL || null, about: "Hey there! I am using Chattar.",
          online: true, lastSeenAt: serverTimestamp(), updatedAt: serverTimestamp(),
        };
        const directoryFields = {
          userId: user.uid, displayName: name, photoUrl: user.photoURL || null,
          about: "Hey there! I am using Chattar.", online: true, visibility: "public",
          lastSeenAt: serverTimestamp(), updatedAt: serverTimestamp(),
        };
        if (profileSnap.exists()) await updateDoc(profileRef, profileFields);
        else await setDoc(profileRef, { ...profileFields, createdAt: serverTimestamp() });
        if (directorySnap.exists()) await updateDoc(directoryRef, directoryFields);
        else await setDoc(directoryRef, { ...directoryFields, createdAt: serverTimestamp() });
      } catch (e) { setError(e.message); }
    };
    syncProfile();
    const q = query(collection(db, "conversations"), where("memberUids", "array-contains", user.uid));
    return onSnapshot(q, (snap) => {
      const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      rows.sort((a, b) => (b.lastMessageAt?.toMillis?.() || 0) - (a.lastMessageAt?.toMillis?.() || 0));
      setConversations(rows);
      setActiveId((current) => current || rows[0]?.id || "");
    }, (e) => setError(e.message));
  }, [user]);

  useEffect(() => {
    if (!activeId || !user || !db) { setMessages([]); return; }
    const q = query(collection(db, "conversations", activeId, "messages"), orderBy("createdAt", "asc"));
    return onSnapshot(q, (snap) => setMessages(snap.docs.map((d) => ({ id: d.id, ...d.data() }))), (e) => setError(e.message));
  }, [activeId, user]);

  const active = useMemo(() => conversations.find((c) => c.id === activeId), [conversations, activeId]);
  const titleFor = (c) => c.type === "self" ? "Saved Messages" : c.type === "group" ? c.title : c.memberNames?.[c.memberUids?.find((id) => id !== user?.uid)] || c.title || "Chat";

  const login = async () => {
    setBusy(true); setError("");
    try { await signInWithPopup(auth, googleProvider); } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  };

  const send = async (event) => {
    event.preventDefault();
    const text = draft.trim();
    if (!text || !active || !user) return;
    setDraft(""); setError("");
    try {
      const name = user.displayName || user.email?.split("@")[0] || "Chattar User";
      await addDoc(collection(db, "conversations", active.id, "messages"), {
        conversationId: active.id, senderId: user.uid, senderName: name,
        memberUids: active.memberUids, text, type: "text", status: "sent",
        reactions: {}, starredBy: [], deleted: false,
        createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
      });
      await updateDoc(doc(db, "conversations", active.id), {
        lastMessageText: text, lastMessageSenderId: user.uid, lastMessageSenderName: name,
        lastMessageType: "text", lastMessageStatus: "sent", lastMessageAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    } catch (e) { setError(e.message); setDraft(text); }
  };

  if (!firebaseConfigured) return <SetupScreen />;
  return <main className="shell">
    <header className="topbar">
      <a className="brand" href="#"><span className="brand-mark"><MessageCircle size={21}/></span>chattar<span className="brand-dot">.</span></a>
      <div className="top-actions">{user ? <><span className="signed-in"><span className="online-dot"/>{user.displayName || user.email}</span><button className="quiet-btn" onClick={() => signOut(auth)}>Sign out</button></> : <button className="signin-btn" disabled={busy} onClick={login}>Continue with Google <ArrowUpRight size={16}/></button>}</div>
    </header>
    {!user ? <section className="hero">
      <div className="hero-copy"><div className="eyebrow"><Sparkles size={14}/> A little closer, every day</div><h1>Good conversations<br/><em>start here.</em></h1><p>Chattar brings your people together in one calm, simple place. Sign in to pick up your conversations.</p><button className="primary-btn" disabled={busy} onClick={login}>Get started with Google <ArrowUpRight size={17}/></button><a className="signin-btn release-link" href="https://github.com/ky437217-oss/chattar/releases" target="_blank" rel="noreferrer">Android APK releases <ArrowUpRight size={16}/></a><div className="trust"><ShieldCheck size={16}/> Your conversations stay between members.</div></div>
      <div className="hero-art"><div className="orb orb-one"/><div className="orb orb-two"/><div className="chat-card card-back"><span className="mini-avatar mint">A</span><div><b>Good to hear from you!</b><small>Just now</small></div></div><div className="chat-card card-front"><div className="bubble-icon"><MessageCircle size={25}/></div><b>Stay in the loop.</b><p>Little moments, shared instantly.</p><div className="avatar-stack"><span>R</span><span>K</span><span>M</span><i>+2</i></div></div></div>
    </section> : <section className="workspace">
      <aside className="sidebar"><div className="side-heading"><div><span className="eyebrow">YOUR SPACE</span><h2>Messages</h2></div><span className="count">{conversations.length}</span></div><div className="search-hint">Your conversations</div>
        {conversations.length ? conversations.map((c) => <button key={c.id} className={`conversation ${activeId === c.id ? "active" : ""}`} onClick={() => setActiveId(c.id)}><span className="avatar">{titleFor(c).slice(0,1).toUpperCase()}</span><span className="conversation-copy"><b>{titleFor(c)}</b><small>{c.lastMessageText || "Start a conversation"}</small></span><span className="chevron">›</span></button>) : <div className="empty-list"><MessageCircle size={22}/><b>No conversations yet</b><p>Your chats will appear here when someone starts a conversation with you.</p></div>}
        <div className="account"><img src={user.photoURL || ""} onError={(e) => { e.currentTarget.style.display = "none"; }} alt=""/><div><b>{user.displayName || "Chattar member"}</b><small>Signed in</small></div><span className="online-dot"/></div>
      </aside>
      <section className="chat-panel">{active ? <><div className="chat-header"><span className="avatar">{titleFor(active).slice(0,1).toUpperCase()}</span><div><b>{titleFor(active)}</b><small>Chattar conversation</small></div></div><div className="messages">{messages.map((m) => <div key={m.id} className={`message-row ${m.senderId === user.uid ? "mine" : ""}`}><div className="message"><p>{m.deleted ? "This message was deleted" : m.text}</p><small>{m.senderId === user.uid ? "You" : m.senderName || "Member"} {m.createdAt?.toDate ? "· " + m.createdAt.toDate().toLocaleTimeString([], {hour:"2-digit",minute:"2-digit"}) : ""}</small></div></div>)}</div><form className="composer" onSubmit={send}><input value={draft} onChange={(e) => setDraft(e.target.value)} placeholder="Write a message…" maxLength={2000}/><button aria-label="Send message" disabled={!draft.trim()}><Send size={18}/></button></form></> : <div className="welcome-chat"><div className="welcome-icon"><MessageCircle size={30}/></div><h2>Your conversations, in one place.</h2><p>Choose a chat to start catching up.</p></div>}</section>
    </section>}
    {error && <div className="toast" role="alert">{error}<button onClick={() => setError("")}>Dismiss</button></div>}
    <footer><span>© {new Date().getFullYear()} Chattar</span><span>Made for meaningful conversations</span></footer>
  </main>;
}

function SetupScreen() {
  return <main className="setup"><div className="brand"><span className="brand-mark"><MessageCircle size={21}/></span>chattar<span className="brand-dot">.</span></div><div className="setup-card"><div className="welcome-icon"><CircleUserRound size={28}/></div><h1>One quick setup step.</h1><p>Add your Firebase web app settings to <code>web/.env</code> to connect Chattar Web to the same Firebase project as Android.</p><ul>{missing.map((m) => <li key={m}>{m}</li>)}</ul><p className="muted">No credentials are committed to this repository.</p></div></main>;
}

createRoot(document.getElementById("root")).render(<App/>);