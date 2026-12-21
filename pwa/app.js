// ODDS 24 — Companion PWA (ES Modules + Firebase Web SDK v10)
// Connects to the exact same Firestore database as the Android app without altering firestore.rules.

import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  onAuthStateChanged,
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  updateProfile,
  signOut
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  query,
  where,
  onSnapshot,
  setDoc,
  addDoc,
  updateDoc,
  deleteDoc,
  runTransaction,
  serverTimestamp,
  getDocs
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

const DEFAULT_PROJECT_ID = "gen-lang-client-0139397408";
const DEFAULT_DB_ID = "ai-studio-android-remixodd-2cfe1a7a-f4c2-4ed0-bc45-2f7f56c7a3cc";
const DEFAULT_AUTH_DOMAIN = "gen-lang-client-0139397408.firebaseapp.com";
const DEFAULT_STORAGE_BUCKET = "gen-lang-client-0139397408.firebasestorage.app";
const DEFAULT_SENDER_ID = "299589069367";
const QUICK_REACTIONS = ["🔥", "👍", "🎯", "✅", "😂", "🙏"];
const MAX_VOICE_SEC = 20;
const MAX_AUDIO_BASE64 = 175000;

const $ = (id) => document.getElementById(id);

function el(tag, props = {}, children = []) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(props)) {
    if (k === "className") node.className = v;
    else if (k === "text") node.textContent = v;
    else if (k.startsWith("on") && typeof v === "function") node.addEventListener(k.slice(2).toLowerCase(), v);
    else if (v !== null && v !== undefined) node.setAttribute(k, String(v));
  }
  for (const child of children) {
    if (child !== null && child !== undefined) {
      node.appendChild(typeof child === "string" ? document.createTextNode(child) : child);
    }
  }
  return node;
}

function showToast(msg) {
  const t = $("toast");
  t.textContent = msg;
  t.classList.remove("hidden");
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => t.classList.add("hidden"), 2800);
}

function formatTime(ts) {
  if (!ts || typeof ts.toDate !== "function") return "Sasa hivi";
  const d = ts.toDate();
  return `${String(d.getHours()).padStart(2, "0")}:${String(d.getMinutes()).padStart(2, "0")}`;
}

function buildHandle(name) {
  const clean = (name || "mdau").toLowerCase().replace(/[^a-z0-9]/g, "").slice(0, 20);
  return `@${clean || "mdau"}`;
}

function genInviteCode() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let out = "ODDS-";
  for (let i = 0; i < 6; i++) out += chars[Math.floor(Math.random() * chars.length)];
  return out;
}

function openModal(contentNode) {
  const sheet = $("modal-sheet");
  sheet.replaceChildren(contentNode);
  $("modal-backdrop").classList.remove("hidden");
}

function closeModal() {
  $("modal-backdrop").classList.add("hidden");
  $("modal-sheet").replaceChildren();
}

$("modal-backdrop").addEventListener("click", (e) => {
  if (e.target === $("modal-backdrop")) closeModal();
});

// Register Service Worker & install prompt
let deferredInstallPrompt = null;
if ("serviceWorker" in navigator) {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  });
}
window.addEventListener("beforeinstallprompt", (e) => {
  e.preventDefault();
  deferredInstallPrompt = e;
  $("btn-install-pwa")?.classList.remove("hidden");
});
$("btn-install-pwa")?.addEventListener("click", async () => {
  if (!deferredInstallPrompt) return;
  deferredInstallPrompt.prompt();
  await deferredInstallPrompt.userChoice.catch(() => {});
  deferredInstallPrompt = null;
  $("btn-install-pwa").classList.add("hidden");
});

// Resolve Firebase Web App config from optional ./firebase-config.js or localStorage
async function loadConfig() {
  try {
    const mod = await import("./firebase-config.js");
    if (mod?.firebaseConfig?.apiKey && !mod.firebaseConfig.apiKey.startsWith("REPLACE_")) {
      return {
        firebaseConfig: mod.firebaseConfig,
        databaseId: mod.FIRESTORE_DATABASE_ID || DEFAULT_DB_ID
      };
    }
  } catch {
    // Optional local config file not created yet; fall back to localStorage setup form.
  }

  try {
    const raw = localStorage.getItem("odds24_pwa_firebase_cfg");
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed.apiKey && parsed.appId) {
        return {
          firebaseConfig: {
            apiKey: parsed.apiKey,
            authDomain: DEFAULT_AUTH_DOMAIN,
            projectId: DEFAULT_PROJECT_ID,
            storageBucket: DEFAULT_STORAGE_BUCKET,
            messagingSenderId: DEFAULT_SENDER_ID,
            appId: parsed.appId
          },
          databaseId: DEFAULT_DB_ID
        };
      }
    }
  } catch {
    // Ignore malformed localStorage entries.
  }
  return null;
}

const state = {
  user: null,
  activeTab: "feed",
  slipFilter: "ALL",
  groupsMineOnly: false,
  selectedGroupId: null,
  groupSubTab: "chat",
  slips: [],
  groups: [],
  groupMessages: [],
  groupPolls: [],
  loungeMessages: [],
  replyTarget: null,
  unsubs: [],
  groupUnsubs: [],
  mediaRecorder: null,
  recordChunks: [],
  recordTimer: null,
  recordSec: 0,
  recordStream: null,
  currentAudio: null
};

async function boot() {
  const cfg = await loadConfig();
  if (!cfg) {
    $("setup-view").classList.remove("hidden");
    $("inline-config-form").addEventListener("submit", (e) => {
      e.preventDefault();
      const apiKey = $("cfg-api-key").value.trim();
      const appId = $("cfg-app-id").value.trim();
      if (!apiKey || !appId) return;
      localStorage.setItem("odds24_pwa_firebase_cfg", JSON.stringify({ apiKey, appId }));
      window.location.reload();
    });
    return;
  }

  const app = initializeApp(cfg.firebaseConfig);
  const auth = getAuth(app);
  const db = getFirestore(app, cfg.databaseId);

  let authMode = "signin";
  const setAuthMode = (mode) => {
    authMode = mode;
    $("auth-tab-signin").classList.toggle("active", mode === "signin");
    $("auth-tab-register").classList.toggle("active", mode === "register");
    $("auth-name").classList.toggle("hidden", mode !== "register");
    $("auth-submit-btn").textContent = mode === "register" ? "Fungua Akaunti" : "Ingia";
    $("auth-error").classList.add("hidden");
  };
  $("auth-tab-signin").addEventListener("click", () => setAuthMode("signin"));
  $("auth-tab-register").addEventListener("click", () => setAuthMode("register"));

  $("auth-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const errEl = $("auth-error");
    errEl.classList.add("hidden");
    const email = $("auth-email").value.trim();
    const password = $("auth-password").value;
    const name = $("auth-name").value.trim();
    try {
      if (authMode === "register") {
        if (!name) throw new Error("Tafadhali andika jina lako.");
        const cred = await createUserWithEmailAndPassword(auth, email, password);
        await updateProfile(cred.user, { displayName: name });
      } else {
        await signInWithEmailAndPassword(auth, email, password);
      }
    } catch (err) {
      errEl.textContent = err.message || "Imeshindwa kuingia.";
      errEl.classList.remove("hidden");
    }
  });

  $("btn-sign-out").addEventListener("click", () => signOut(auth));

  // Bottom navigation
  document.querySelectorAll(".nav-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.activeTab = btn.dataset.tab;
      document.querySelectorAll(".nav-btn").forEach((b) => b.classList.toggle("active", b === btn));
      $("tab-feed").classList.toggle("hidden", state.activeTab !== "feed");
      $("tab-groups").classList.toggle("hidden", state.activeTab !== "groups");
      $("tab-lounge").classList.toggle("hidden", state.activeTab !== "lounge");
      $("tab-profile").classList.toggle("hidden", state.activeTab !== "profile");
    });
  });

  // Slip status filters
  document.querySelectorAll(".filter-bar .chip").forEach((chip) => {
    chip.addEventListener("click", () => {
      state.slipFilter = chip.dataset.filter;
      document.querySelectorAll(".filter-bar .chip").forEach((c) => c.classList.toggle("active", c === chip));
      renderSlips(db);
    });
  });

  // Group list tabs
  $("groups-tab-all").addEventListener("click", () => {
    state.groupsMineOnly = false;
    $("groups-tab-all").classList.add("active");
    $("groups-tab-mine").classList.remove("active");
    renderGroups(db);
  });
  $("groups-tab-mine").addEventListener("click", () => {
    state.groupsMineOnly = true;
    $("groups-tab-mine").classList.add("active");
    $("groups-tab-all").classList.remove("active");
    renderGroups(db);
  });

  // Group detail sub-tabs (Gumzo | Mikeka | Kura)
  document.querySelectorAll("[data-gsub]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.groupSubTab = btn.dataset.gsub;
      document.querySelectorAll("[data-gsub]").forEach((b) => b.classList.toggle("active", b === btn));
      $("gd-chat-pane").classList.toggle("hidden", state.groupSubTab !== "chat");
      $("gd-slips-pane").classList.toggle("hidden", state.groupSubTab !== "slips");
      $("gd-polls-pane").classList.toggle("hidden", state.groupSubTab !== "polls");
    });
  });

  $("btn-group-back").addEventListener("click", () => closeGroupDetail());
  $("btn-open-post-slip").addEventListener("click", () => openCreateSlipModal(db, "", ""));
  $("btn-open-create-group").addEventListener("click", () => openCreateGroupModal(db));
  $("btn-open-join-code").addEventListener("click", () => openJoinCodeModal(db));
  $("btn-open-create-poll").addEventListener("click", () => openCreatePollModal(db));
  $("btn-chat-attach").addEventListener("click", () => openAttachModal(db));

  $("btn-group-invite").addEventListener("click", () => {
    const grp = currentGroup();
    if (!grp) return;
    const code = grp.inviteCode || grp.id.slice(0, 8);
    const link = `https://odds24.app/join/${code}`;
    openModal(el("div", { className: "stack-form" }, [
      el("h3", { text: `Alika kwenye ${grp.name}` }),
      el("p", { className: "mono emerald", text: `Kodi: ${code}` }),
      el("p", { className: "small muted", text: link }),
      el("button", {
        type: "button",
        className: "btn btn-primary",
        text: "Nakili Link",
        onClick: () => {
          navigator.clipboard?.writeText(link).catch(() => {});
          showToast("Link ya mwaliko imenakiliwa!");
          closeModal();
        }
      }),
      el("button", { type: "button", className: "btn btn-outline", text: "Funga", onClick: closeModal })
    ]));
  });

  $("btn-group-membership").addEventListener("click", () => toggleGroupMembership(db));

  // Group chat composer
  $("gd-chat-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const grp = currentGroup();
    const text = $("gd-chat-input").value.trim();
    if (!grp || !text || !state.user) return;
    try {
      const payload = {
        groupId: grp.id,
        userId: state.user.uid,
        authorName: displayName(),
        text: text.slice(0, 500),
        slipRefId: "",
        slipRefTitle: "",
        messageType: "TEXT",
        visibility: "PUBLIC",
        createdAt: serverTimestamp()
      };
      if (state.replyTarget) {
        payload.replyToMessageId = state.replyTarget.id;
        payload.replyToAuthor = state.replyTarget.author;
        payload.replyToText = state.replyTarget.text.slice(0, 160);
      }
      await addDoc(collection(db, "groups", grp.id, "messages"), payload);
      $("gd-chat-input").value = "";
      state.replyTarget = null;
      renderReplyBar();
    } catch (err) {
      showToast(err.message || "Imeshindwa kutuma ujumbe.");
    }
  });

  // Voice Note Recording
  $("btn-voice-start").addEventListener("click", () => startVoiceRecord());
  $("btn-voice-cancel").addEventListener("click", () => cancelVoiceRecord());
  $("btn-voice-send").addEventListener("click", () => stopAndSendVoice(db));

  // Lounge composer
  $("lounge-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const text = $("lounge-input").value.trim();
    if (!text || !state.user) return;
    try {
      await addDoc(collection(db, "loungeMessages"), {
        userId: state.user.uid,
        authorName: displayName(),
        text: text.slice(0, 500),
        visibility: "PUBLIC",
        createdAt: serverTimestamp()
      });
      $("lounge-input").value = "";
    } catch (err) {
      showToast(err.message || "Imeshindwa kutuma ujumbe.");
    }
  });

  // Auth listener
  onAuthStateChanged(auth, async (user) => {
    clearListeners();
    state.user = user;
    if (!user) {
      closeGroupDetail();
      $("main-view").classList.add("hidden");
      $("auth-view").classList.remove("hidden");
      return;
    }

    $("auth-view").classList.add("hidden");
    $("main-view").classList.remove("hidden");
    renderProfile();

    // Ensure directory entry exists
    try {
      await setDoc(doc(db, "directory", user.uid), {
        userId: user.uid,
        displayName: displayName(),
        handle: buildHandle(displayName()),
        favoriteTeam: "Simba SC",
        visibility: "PUBLIC",
        updatedAt: serverTimestamp()
      });
    } catch {
      // Non-fatal if offline or already set.
    }

    // Live listeners aligned with firestore.rules (visibility == "PUBLIC")
    state.unsubs.push(
      onSnapshot(
        query(collection(db, "slips"), where("visibility", "==", "PUBLIC")),
        (snap) => {
          state.slips = snap.docs
            .map((d) => ({ id: d.id, ...d.data() }))
            .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
          renderSlips(db);
          renderProfile();
          if (state.selectedGroupId) renderGroupDetail(db);
        },
        (err) => showToast(err.message || "Hitilafu ya mikeka.")
      ),
      onSnapshot(
        query(collection(db, "groups"), where("visibility", "==", "PUBLIC")),
        (snap) => {
          state.groups = snap.docs
            .map((d) => ({ id: d.id, ...d.data() }))
            .sort((a, b) => (b.membersCount || 0) - (a.membersCount || 0));
          renderGroups(db);
          renderProfile();
          if (state.selectedGroupId) renderGroupDetail(db);
        },
        (err) => showToast(err.message || "Hitilafu ya magroup.")
      ),
      onSnapshot(
        query(collection(db, "loungeMessages"), where("visibility", "==", "PUBLIC")),
        (snap) => {
          state.loungeMessages = snap.docs
            .map((d) => ({ id: d.id, ...d.data() }))
            .sort((a, b) => (a.createdAt?.seconds || 0) - (b.createdAt?.seconds || 0));
          renderLounge();
        },
        (err) => showToast(err.message || "Hitilafu ya gumzo.")
      )
    );
  });
}

function displayName() {
  return (state.user?.displayName || state.user?.email?.split("@")[0] || "Mdau wa Mikeka").slice(0, 60);
}

function currentGroup() {
  return state.groups.find((g) => g.id === state.selectedGroupId) || null;
}

function clearListeners() {
  state.unsubs.forEach((u) => u());
  state.unsubs = [];
  state.groupUnsubs.forEach((u) => u());
  state.groupUnsubs = [];
}

function setGroupSubTab(tab) {
  state.groupSubTab = tab;
  document.querySelectorAll("[data-gsub]").forEach((b) => b.classList.toggle("active", b.dataset.gsub === tab));
  $("gd-chat-pane").classList.toggle("hidden", tab !== "chat");
  $("gd-slips-pane").classList.toggle("hidden", tab !== "slips");
  $("gd-polls-pane").classList.toggle("hidden", tab !== "polls");
}

function openGroup(db, groupId) {
  state.groupUnsubs.forEach((u) => u());
  state.groupUnsubs = [];
  state.selectedGroupId = groupId;
  state.replyTarget = null;
  renderReplyBar();

  setGroupSubTab("chat");
  $("group-detail-view").classList.remove("hidden");

  state.groupUnsubs.push(
    onSnapshot(
      query(collection(db, "groups", groupId, "messages"), where("visibility", "==", "PUBLIC")),
      (snap) => {
        state.groupMessages = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (a.createdAt?.seconds || 0) - (b.createdAt?.seconds || 0));
        renderGroupMessages(db);
      },
      (err) => showToast(err.message)
    ),
    onSnapshot(
      query(collection(db, "groups", groupId, "polls"), where("visibility", "==", "PUBLIC")),
      (snap) => {
        state.groupPolls = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
        renderGroupPolls(db);
      },
      (err) => showToast(err.message)
    )
  );
  renderGroupDetail(db);
}

function closeGroupDetail() {
  cancelVoiceRecord();
  state.groupUnsubs.forEach((u) => u());
  state.groupUnsubs = [];
  state.selectedGroupId = null;
  $("group-detail-view").classList.add("hidden");
}

function renderProfile() {
  if (!state.user) return;
  const uid = state.user.uid;
  $("profile-avatar").textContent = displayName().slice(0, 2).toUpperCase();
  $("profile-name").textContent = displayName();
  $("profile-email").textContent = state.user.email || "";
  $("stat-slips").textContent = String(state.slips.filter((s) => s.userId === uid).length);
  $("stat-groups").textContent = String(state.groups.filter((g) => (g.memberUids || []).includes(uid)).length);
  $("stat-won").textContent = String(state.slips.filter((s) => s.userId === uid && s.status === "WON").length);
}

function statusBadge(status) {
  if (status === "WON") return el("span", { className: "badge badge-emerald", text: "IMETIKI" });
  if (status === "LOST") return el("span", { className: "badge badge-coral", text: "IMECHANA" });
  return el("span", { className: "badge badge-amber", text: "INAPUMUA" });
}

function buildSlipCard(db, slip, options = {}) {
  const uid = state.user?.uid;
  const liked = (slip.likedByUserIds || []).includes(uid);
  const picksEl = el("div", { className: "picks-list" },
    (slip.picks || []).slice(0, 5).map((p) => el("div", { text: `• ${p}` }))
  );

  const actions = [
    el("button", {
      type: "button",
      className: `btn btn-sm ${liked ? "btn-primary" : "btn-outline"}`,
      text: `${liked ? "♥" : "♡"} ${(slip.likedByUserIds || []).length}`,
      onClick: () => toggleSlipLike(db, slip)
    })
  ];
  if (slip.bookieCode) {
    actions.push(el("button", {
      type: "button",
      className: "btn btn-sm btn-outline mono",
      text: `Kodi: ${slip.bookieCode}`,
      onClick: () => {
        navigator.clipboard?.writeText(slip.bookieCode).catch(() => {});
        showToast("Kodi imenakiliwa!");
      }
    }));
  }
  if (options.inGroup && options.canPin) {
    actions.push(el("button", {
      type: "button",
      className: "btn btn-sm btn-outline",
      text: "📌 Bandika Juu",
      onClick: () => pinSlip(db, state.selectedGroupId, slip)
    }));
  }
  if (options.inGroup) {
    actions.push(el("button", {
      type: "button",
      className: "btn btn-sm btn-outline",
      text: "💬 Jadili",
      onClick: () => shareSlipToGroup(db, state.selectedGroupId, slip, "", "")
    }));
  }

  return el("article", { className: "item-card" }, [
    el("div", { className: "item-header" }, [
      el("div", {}, [
        el("strong", { text: slip.title || "Mkeka" }),
        el("div", { className: "small muted", text: `${slip.authorName || "Mdau"} • ${slip.bookieName || "Soka"}` })
      ]),
      el("div", { className: "row-gap" }, [
        slip.totalOdds ? el("span", { className: "badge badge-cyan mono", text: `${slip.totalOdds}x` }) : null,
        statusBadge(slip.status)
      ])
    ]),
    slip.note ? el("p", { className: "small", text: slip.note }) : null,
    picksEl,
    el("div", { className: "action-row" }, actions)
  ]);
}

function renderSlips(db) {
  const list = $("slips-list");
  const filtered = state.slips.filter((s) => state.slipFilter === "ALL" || s.status === state.slipFilter);
  if (!filtered.length) {
    list.replaceChildren(el("div", { className: "empty-state", text: "Hakuna mikeka bado. Bonyeza + Mkeka kutuma wako!" }));
    return;
  }
  list.replaceChildren(...filtered.map((s) => buildSlipCard(db, s)));
}

function renderGroups(db) {
  const list = $("groups-list");
  const uid = state.user?.uid;
  const rows = state.groupsMineOnly ? state.groups.filter((g) => (g.memberUids || []).includes(uid)) : state.groups;
  if (!rows.length) {
    list.replaceChildren(el("div", { className: "empty-state", text: "Hakuna magroup bado. Bonyeza + Unda kuanza!" }));
    return;
  }
  list.replaceChildren(...rows.map((g) =>
    el("div", { className: "group-row", onClick: () => openGroup(db, g.id) }, [
      el("div", { className: "group-avatar", text: (g.name || "GR").slice(0, 2).toUpperCase() }),
      el("div", { className: "group-meta" }, [
        el("h3", { text: g.name }),
        el("div", { className: "small amber", text: `${g.category || "Jumla"} • ${g.membersCount || 0} wanachama` }),
        g.description ? el("div", { className: "small muted", text: g.description }) : null
      ])
    ])
  ));
}

function renderGroupDetail(db) {
  const grp = currentGroup();
  if (!grp) return;
  const uid = state.user?.uid;
  const isMember = (grp.memberUids || []).includes(uid);
  const canPin = isMember || grp.creatorId === uid;

  $("gd-name").textContent = grp.name;
  $("gd-subtitle").textContent = `${grp.category || "Jumla"} • ${grp.membersCount || 0} wanachama`;
  const mBtn = $("btn-group-membership");
  mBtn.textContent = isMember ? "Jitoe" : "Jiunge";
  mBtn.className = isMember ? "btn btn-outline btn-sm" : "btn btn-primary btn-sm";

  // WhatsApp-style pinned banner
  const pinBar = $("gd-pin-bar");
  const hasSlip = grp.pinnedSlipId && grp.pinnedSlipTitle;
  const hasNote = Boolean(grp.pinnedNote);
  if (!hasSlip && !hasNote) {
    pinBar.classList.add("hidden");
  } else {
    pinBar.classList.remove("hidden");
    pinBar.classList.toggle("note", !hasSlip);
    const label = hasSlip
      ? `📌 Mkeka Uliobandikwa${grp.pinnedSlipOdds ? ` • ${grp.pinnedSlipOdds}x` : ""}`
      : "📌 Tip / Tangazo";
    const body = hasSlip
      ? `${grp.pinnedSlipTitle}${grp.pinnedSlipCode ? ` (${grp.pinnedSlipCode})` : ""}`
      : grp.pinnedNote;

    pinBar.replaceChildren(
      el("div", {
        className: "pin-bar-text",
        onClick: () => {
          setGroupSubTab("chat");
          state.replyTarget = {
            id: hasSlip ? grp.pinnedSlipId : "pin_note",
            author: grp.pinnedByName || (hasSlip ? "Mkeka" : "Tangazo"),
            text: body
          };
          renderReplyBar();
          $("gd-chat-input")?.focus();
        }
      }, [
        el("strong", { text: grp.pinnedByName ? `${label} • ${grp.pinnedByName}` : label }),
        el("span", { text: body })
      ]),
      canPin ? el("button", {
        type: "button",
        className: "icon-btn",
        text: "×",
        "aria-label": "Ondoa",
        onClick: (e) => {
          e.stopPropagation();
          clearPin(db, grp.id);
        }
      }) : null
    );
  }

  // Group slips tab
  const gSlips = state.slips.filter((s) => s.groupId === grp.id);
  const sList = $("gd-slips-list");
  if (!gSlips.length) {
    sList.replaceChildren(el("div", { className: "empty-state", text: "Hakuna mikeka kwenye group hili bado." }));
  } else {
    sList.replaceChildren(...gSlips.map((s) => buildSlipCard(db, s, { inGroup: true, canPin })));
  }

  renderGroupMessages(db);
  renderGroupPolls(db);
}

function renderReplyBar() {
  const bar = $("gd-reply-bar");
  if (!state.replyTarget) {
    bar.classList.add("hidden");
    return;
  }
  bar.classList.remove("hidden");
  bar.replaceChildren(
    el("div", { className: "reply-preview-text" }, [
      el("strong", { className: "emerald", text: `Unamjibu ${state.replyTarget.author}` }),
      el("div", { className: "small muted", text: state.replyTarget.text })
    ]),
    el("button", {
      type: "button",
      className: "icon-btn",
      text: "×",
      onClick: () => {
        state.replyTarget = null;
        renderReplyBar();
      }
    })
  );
}

function renderGroupMessages(db) {
  const stream = $("gd-messages");
  const grp = currentGroup();
  if (!grp) return;
  const uid = state.user?.uid;
  const canPin = (grp.memberUids || []).includes(uid) || grp.creatorId === uid;
  const slipsMap = new Map(state.slips.map((s) => [s.id, s]));

  const nodes = [
    el("div", { className: "info-pill", text: "Gusa ujumbe au mkeka kujibu, kubandika juu (pin) au kuweka reaction" })
  ];

  for (const msg of state.groupMessages) {
    const mine = msg.userId === uid;
    const linkedSlip = msg.slipRefId ? slipsMap.get(msg.slipRefId) : null;
    const children = [];

    if (!mine) children.push(el("div", { className: "bubble-author", text: msg.authorName || "Mdau" }));
    if (msg.tipTag) children.push(el("span", { className: "badge badge-coral", text: msg.tipTag }));
    if (msg.replyToAuthor && msg.replyToText) {
      children.push(el("div", { className: "bubble-quote" }, [
        el("strong", { className: "cyan", text: msg.replyToAuthor }),
        el("div", { className: "muted", text: msg.replyToText })
      ]));
    }

    if (msg.messageType === "VOICE" && msg.audioBase64) {
      children.push(el("button", {
        type: "button",
        className: "btn btn-sm btn-outline",
        text: `▶ Voice Note (${msg.audioDurationSec || 1}s)`,
        onClick: (e) => {
          e.stopPropagation();
          playVoiceBase64(msg.audioBase64);
        }
      }));
    } else if (msg.messageType === "SLIP" || msg.slipRefId) {
      children.push(el("div", { className: "bubble-slip" }, [
        el("strong", { text: linkedSlip?.title || msg.slipRefTitle || "Mkeka" }),
        linkedSlip?.totalOdds ? el("span", { className: "badge badge-emerald mono", text: `${linkedSlip.totalOdds}x` }) : null,
        linkedSlip?.bookieCode ? el("span", { className: "small amber mono", text: `Kodi: ${linkedSlip.bookieCode}` }) : null,
        ...(linkedSlip?.picks || []).slice(0, 3).map((p) => el("div", { className: "small", text: `• ${p}` }))
      ]));
      if (msg.text) children.push(el("div", { text: msg.text }));
    } else {
      children.push(el("div", { text: msg.text || "" }));
    }

    children.push(el("span", { className: "bubble-time", text: formatTime(msg.createdAt) }));

    // Grouped reaction pills
    const counts = {};
    for (const em of Object.values(msg.reactionsByUser || {})) {
      if (em) counts[em] = (counts[em] || 0) + 1;
    }
    const myReaction = (msg.reactionsByUser || {})[uid];
    const reactRow = Object.keys(counts).length
      ? el("div", { className: "reactions-row" },
          Object.entries(counts).map(([emoji, count]) =>
            el("button", {
              type: "button",
              className: `react-pill ${myReaction === emoji ? "mine" : ""}`,
              text: `${emoji} ${count}`,
              onClick: (e) => {
                e.stopPropagation();
                toggleReaction(db, grp.id, msg.id, emoji);
              }
            })
          )
        )
      : null;

    nodes.push(
      el("div", { className: `bubble-wrap ${mine ? "mine" : ""}` }, [
        el("div", {
          className: "bubble",
          onClick: () => openMessageActions(db, grp, msg, linkedSlip, canPin)
        }, children),
        reactRow
      ])
    );
  }

  stream.replaceChildren(...nodes);
  stream.scrollTop = stream.scrollHeight;
}

function renderGroupPolls(db) {
  const list = $("gd-polls-list");
  const grp = currentGroup();
  if (!grp) return;
  const uid = state.user?.uid;
  if (!state.groupPolls.length) {
    list.replaceChildren(el("div", { className: "empty-state", text: "Hakuna kura bado. Bonyeza + Unda Kura!" }));
    return;
  }
  list.replaceChildren(...state.groupPolls.map((poll) => {
    const votes = poll.votesByUser || {};
    const total = Object.keys(votes).length;
    const myVote = votes[uid];
    return el("article", { className: "poll-card" }, [
      el("div", { className: "small cyan", text: poll.authorName || "Mdau" }),
      el("strong", { text: poll.question }),
      ...(poll.options || []).map((opt, idx) => {
        const count = Object.values(votes).filter((v) => Number(v) === idx).length;
        const pct = total ? Math.round((count / total) * 100) : 0;
        const btn = el("button", {
          type: "button",
          className: `poll-opt ${Number(myVote) === idx ? "selected" : ""}`,
          onClick: () => votePoll(db, grp.id, poll.id, idx)
        }, [
          el("div", { className: "poll-opt-fill", style: `width:${pct}%` }),
          el("span", { text: opt }),
          el("span", { className: "mono", text: `${pct}%` })
        ]);
        return btn;
      }),
      el("div", { className: "small muted", text: `${total} kura` })
    ]);
  }));
}

function renderLounge() {
  const stream = $("lounge-messages");
  const uid = state.user?.uid;
  if (!state.loungeMessages.length) {
    stream.replaceChildren(el("div", { className: "empty-state", text: "Anza mazungumzo ya wazi hapa!" }));
    return;
  }
  stream.replaceChildren(...state.loungeMessages.map((msg) => {
    const mine = msg.userId === uid;
    return el("div", { className: `bubble-wrap ${mine ? "mine" : ""}` }, [
      el("div", { className: "bubble" }, [
        !mine ? el("div", { className: "bubble-author", text: msg.authorName || "Mdau" }) : null,
        el("div", { text: msg.text || "" }),
        el("span", { className: "bubble-time", text: formatTime(msg.createdAt) })
      ])
    ]);
  }));
  stream.scrollTop = stream.scrollHeight;
}

// --- Firestore Actions ---

async function toggleSlipLike(db, slip) {
  const uid = state.user?.uid;
  if (!uid) return;
  const list = [...(slip.likedByUserIds || [])];
  const idx = list.indexOf(uid);
  if (idx >= 0) list.splice(idx, 1);
  else if (list.length < 200) list.push(uid);
  await updateDoc(doc(db, "slips", slip.id), {
    likedByUserIds: list,
    updatedAt: serverTimestamp()
  });
}

async function toggleGroupMembership(db) {
  const grp = currentGroup();
  const uid = state.user?.uid;
  if (!grp || !uid) return;
  const ref = doc(db, "groups", grp.id);
  await runTransaction(db, async (tx) => {
    const snap = await tx.get(ref);
    const list = [...(snap.data()?.memberUids || [])];
    const i = list.indexOf(uid);
    if (i >= 0) list.splice(i, 1);
    else if (list.length < 200) list.push(uid);
    tx.update(ref, { memberUids: list, membersCount: list.length, updatedAt: serverTimestamp() });
  });
}

async function pinSlip(db, groupId, slip) {
  try {
    await updateDoc(doc(db, "groups", groupId), {
      pinnedNote: "",
      pinnedSlipId: slip.id,
      pinnedSlipTitle: (slip.title || "").slice(0, 100),
      pinnedSlipOdds: (slip.totalOdds || "").slice(0, 20),
      pinnedSlipCode: (slip.bookieCode || "").slice(0, 60),
      pinnedByName: displayName(),
      updatedAt: serverTimestamp()
    });
    showToast(`Mkeka "${slip.title}" umebandikwa juu!`);
  } catch (err) {
    showToast(err.message || "Imeshindwa kubandika mkeka.");
  }
}

async function pinNote(db, groupId, note) {
  try {
    await updateDoc(doc(db, "groups", groupId), {
      pinnedNote: note.trim().slice(0, 240),
      pinnedSlipId: "",
      pinnedSlipTitle: "",
      pinnedSlipOdds: "",
      pinnedSlipCode: "",
      pinnedByName: note.trim() ? displayName() : "",
      updatedAt: serverTimestamp()
    });
    showToast("Tangazo limebandikwa juu!");
  } catch (err) {
    showToast(err.message || "Imeshindwa kubandika tangazo.");
  }
}

async function clearPin(db, groupId) {
  await updateDoc(doc(db, "groups", groupId), {
    pinnedNote: "",
    pinnedSlipId: "",
    pinnedSlipTitle: "",
    pinnedSlipOdds: "",
    pinnedSlipCode: "",
    pinnedByName: "",
    updatedAt: serverTimestamp()
  });
  showToast("Kipini kimeondolewa.");
}

async function shareSlipToGroup(db, groupId, slip, comment, tipTag) {
  if (!groupId || !state.user) return;
  const payload = {
    groupId,
    userId: state.user.uid,
    authorName: displayName(),
    text: (comment || slip.note || "").slice(0, 500),
    slipRefId: slip.id,
    slipRefTitle: (slip.title || "Mkeka").slice(0, 100),
    messageType: "SLIP",
    visibility: "PUBLIC",
    createdAt: serverTimestamp()
  };
  if (tipTag) payload.tipTag = tipTag.slice(0, 30);
  await addDoc(collection(db, "groups", groupId, "messages"), payload);
  setGroupSubTab("chat");
  showToast("Mkeka umetumwa kwenye gumzo!");
}

async function toggleReaction(db, groupId, msgId, emoji) {
  const uid = state.user?.uid;
  if (!uid) return;
  const ref = doc(db, "groups", groupId, "messages", msgId);
  await runTransaction(db, async (tx) => {
    const snap = await tx.get(ref);
    const map = { ...(snap.data()?.reactionsByUser || {}) };
    if (map[uid] === emoji) delete map[uid];
    else map[uid] = emoji;
    tx.update(ref, { reactionsByUser: map });
  });
}

async function votePoll(db, groupId, pollId, optionIndex) {
  const uid = state.user?.uid;
  if (!uid) return;
  const ref = doc(db, "groups", groupId, "polls", pollId);
  await runTransaction(db, async (tx) => {
    const snap = await tx.get(ref);
    const votes = { ...(snap.data()?.votesByUser || {}) };
    votes[uid] = optionIndex;
    tx.update(ref, { votesByUser: votes, updatedAt: serverTimestamp() });
  });
}

// --- Voice Note (MediaRecorder) ---

function playVoiceBase64(base64) {
  if (state.currentAudio) {
    state.currentAudio.pause();
    state.currentAudio = null;
  }
  const mime = base64.startsWith("GkXf") ? "audio/webm" : "audio/mp4";
  const audio = new Audio(`data:${mime};base64,${base64}`);
  state.currentAudio = audio;
  audio.play().catch(() => showToast("Imeshindwa kucheza voice note."));
}

async function startVoiceRecord() {
  if (!navigator.mediaDevices?.getUserMedia) {
    showToast("Kivinjari hiki hakiungi mkono kurekodi sauti.");
    return;
  }
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    state.recordStream = stream;
    state.recordChunks = [];
    const mime = MediaRecorder.isTypeSupported("audio/mp4")
      ? "audio/mp4"
      : (MediaRecorder.isTypeSupported("audio/webm;codecs=opus") ? "audio/webm;codecs=opus" : "");
    const mr = new MediaRecorder(stream, mime ? { mimeType: mime, audioBitsPerSecond: 24000 } : { audioBitsPerSecond: 24000 });
    state.mediaRecorder = mr;
    mr.ondataavailable = (e) => { if (e.data.size > 0) state.recordChunks.push(e.data); };
    mr.start();
    state.recordSec = 0;
    $("gd-chat-form").classList.add("hidden");
    $("gd-record-bar").classList.remove("hidden");
    $("gd-record-timer").textContent = `Inarekodi 0:00 / 0:${MAX_VOICE_SEC}`;
    state.recordTimer = setInterval(() => {
      state.recordSec += 1;
      $("gd-record-timer").textContent = `Inarekodi 0:${String(state.recordSec).padStart(2, "0")} / 0:${MAX_VOICE_SEC}`;
      if (state.recordSec >= MAX_VOICE_SEC) {
        $("btn-voice-send").click();
      }
    }, 1000);
  } catch {
    showToast("Ruhusa ya maikrofoni inahitajika.");
  }
}

function cancelVoiceRecord() {
  clearInterval(state.recordTimer);
  if (state.mediaRecorder && state.mediaRecorder.state !== "inactive") {
    try { state.mediaRecorder.stop(); } catch {}
  }
  state.recordStream?.getTracks().forEach((t) => t.stop());
  state.mediaRecorder = null;
  state.recordStream = null;
  state.recordChunks = [];
  $("gd-record-bar")?.classList.add("hidden");
  $("gd-chat-form")?.classList.remove("hidden");
}

function stopAndSendVoice(db) {
  const mr = state.mediaRecorder;
  const grp = currentGroup();
  const duration = Math.max(1, state.recordSec);
  if (!mr || !grp || !state.user) return cancelVoiceRecord();
  clearInterval(state.recordTimer);
  mr.onstop = () => {
    const blob = new Blob(state.recordChunks, { type: mr.mimeType || "audio/mp4" });
    state.recordStream?.getTracks().forEach((t) => t.stop());
    state.mediaRecorder = null;
    state.recordStream = null;
    $("gd-record-bar").classList.add("hidden");
    $("gd-chat-form").classList.remove("hidden");

    const reader = new FileReader();
    reader.onloadend = async () => {
      const dataUrl = String(reader.result || "");
      const base64 = dataUrl.includes(",") ? dataUrl.split(",")[1] : dataUrl;
      if (!base64 || base64.length > MAX_AUDIO_BASE64) {
        showToast("Voice note ni kubwa sana. Rekodi fupi zaidi.");
        return;
      }
      try {
        await addDoc(collection(db, "groups", grp.id, "messages"), {
          groupId: grp.id,
          userId: state.user.uid,
          authorName: displayName(),
          text: "",
          slipRefId: "",
          slipRefTitle: "",
          messageType: "VOICE",
          audioBase64: base64,
          audioDurationSec: duration,
          visibility: "PUBLIC",
          createdAt: serverTimestamp()
        });
      } catch (err) {
        showToast(err.message || "Imeshindwa kutuma voice note.");
      }
    };
    reader.readAsDataURL(blob);
  };
  mr.stop();
}

// --- Modals ---

function openMessageActions(db, grp, msg, linkedSlip, canPin) {
  const myReaction = (msg.reactionsByUser || {})[state.user?.uid];
  const snippet = msg.messageType === "SLIP"
    ? msg.slipRefTitle
    : (msg.messageType === "VOICE" ? `Voice Note (${msg.audioDurationSec || 1}s)` : (msg.text || "").slice(0, 120));

  const items = [
    el("div", { className: "emoji-bar" },
      QUICK_REACTIONS.map((emoji) => el("button", {
        type: "button",
        className: `emoji-btn ${myReaction === emoji ? "active" : ""}`,
        text: emoji,
        onClick: () => {
          toggleReaction(db, grp.id, msg.id, emoji);
          closeModal();
        }
      }))
    ),
    el("button", {
      type: "button",
      className: "btn btn-outline",
      text: "↩ Jibu",
      onClick: () => {
        state.replyTarget = { id: msg.id, author: msg.authorName || "Mdau", text: snippet };
        renderReplyBar();
        closeModal();
      }
    })
  ];

  if (canPin && linkedSlip) {
    items.push(el("button", {
      type: "button",
      className: "btn btn-outline",
      text: `📌 Bandika Mkeka: ${linkedSlip.title}`,
      onClick: () => { pinSlip(db, grp.id, linkedSlip); closeModal(); }
    }));
  } else if (canPin && msg.text) {
    items.push(el("button", {
      type: "button",
      className: "btn btn-outline",
      text: "📌 Bandika Tip hii juu",
      onClick: () => { pinNote(db, grp.id, msg.text); closeModal(); }
    }));
  }

  if (msg.userId === state.user?.uid) {
    items.push(el("button", {
      type: "button",
      className: "btn btn-danger",
      text: "Futa Ujumbe",
      onClick: async () => {
        await deleteDoc(doc(db, "groups", grp.id, "messages", msg.id));
        closeModal();
      }
    }));
  }
  openModal(el("div", { className: "stack-form" }, items));
}

function openAttachModal(db) {
  const grp = currentGroup();
  if (!grp) return;
  const canPin = (grp.memberUids || []).includes(state.user?.uid) || grp.creatorId === state.user?.uid;
  const btns = [
    el("h3", { text: "Tuma kwenye Group" }),
    el("button", {
      type: "button",
      className: "btn btn-primary",
      text: "+ Mkeka Mpya",
      onClick: () => openCreateSlipModal(db, grp.id, grp.name)
    }),
    el("button", {
      type: "button",
      className: "btn btn-outline",
      text: "Chagua Mkeka Uliopo",
      onClick: () => openShareSlipPicker(db, grp.id)
    }),
    el("button", {
      type: "button",
      className: "btn btn-outline",
      text: "Unda Kura",
      onClick: () => openCreatePollModal(db)
    })
  ];
  if (canPin) {
    btns.push(el("button", {
      type: "button",
      className: "btn btn-outline",
      text: "📌 Bandika Tip / Tangazo",
      onClick: () => {
        const input = el("textarea", { rows: 3, maxlength: 240, placeholder: "Andika tangazo au tip fupi..." });
        input.value = grp.pinnedNote || "";
        openModal(el("div", { className: "stack-form" }, [
          el("h3", { text: "Bandika Tip / Tangazo" }),
          input,
          el("button", {
            type: "button",
            className: "btn btn-primary",
            text: "Bandika Juu",
            onClick: () => { pinNote(db, grp.id, input.value); closeModal(); }
          })
        ]));
      }
    }));
  }
  openModal(el("div", { className: "stack-form" }, btns));
}

function openShareSlipPicker(db, groupId) {
  const list = state.slips.slice(0, 20);
  if (!list.length) {
    openModal(el("div", { className: "stack-form" }, [
      el("p", { className: "muted", text: "Hakuna mikeka bado." }),
      el("button", { type: "button", className: "btn btn-outline", text: "Funga", onClick: closeModal })
    ]));
    return;
  }
  const tagSel = el("select", {}, [
    el("option", { value: "", text: "Lebo: Kawaida" }),
    el("option", { value: "Moto", text: "Moto" }),
    el("option", { value: "Salama", text: "Salama" }),
    el("option", { value: "Hatari", text: "Hatari" })
  ]);
  openModal(el("div", { className: "stack-form" }, [
    el("h3", { text: "Chagua Mkeka" }),
    tagSel,
    ...list.map((s) => el("button", {
      type: "button",
      className: "btn btn-outline",
      text: `${s.title}${s.totalOdds ? ` (${s.totalOdds}x)` : ""}`,
      onClick: () => { shareSlipToGroup(db, groupId, s, "", tagSel.value); closeModal(); }
    }))
  ]));
}

function openCreateSlipModal(db, groupId, groupName) {
  const title = el("input", { type: "text", placeholder: "Kichwa cha mkeka", maxlength: 100 });
  const bookie = el("input", { type: "text", placeholder: "Kampuni (mf. BetPawa)", maxlength: 40 });
  const code = el("input", { type: "text", placeholder: "Kodi (hiari)", maxlength: 60 });
  const odds = el("input", { type: "text", placeholder: "Jumla ya Odds (mf. 12.50)", maxlength: 20 });
  const note = el("textarea", { rows: 2, placeholder: "Maelezo mafupi...", maxlength: 600 });
  const picks = el("textarea", { rows: 3, placeholder: "Chaguzi (moja kwa kila mstari)", maxlength: 1200 });

  openModal(el("form", {
    className: "stack-form",
    onSubmit: async (e) => {
      e.preventDefault();
      if (!title.value.trim() || !state.user) return showToast("Andika kichwa cha mkeka.");
      const pickList = picks.value.split("\n").map((x) => x.trim().slice(0, 120)).filter(Boolean).slice(0, 25);
      const docRef = await addDoc(collection(db, "slips"), {
        userId: state.user.uid,
        authorName: displayName(),
        authorHandle: buildHandle(displayName()),
        groupId: groupId || "",
        groupName: groupName || "",
        title: title.value.trim().slice(0, 100),
        bookieName: bookie.value.trim().slice(0, 40),
        bookieCode: code.value.trim().slice(0, 60),
        totalOdds: odds.value.trim().slice(0, 20),
        note: note.value.trim().slice(0, 600),
        picks: pickList,
        status: "PENDING",
        visibility: "PUBLIC",
        likedByUserIds: [],
        commentsCount: 0,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      if (groupId) {
        await shareSlipToGroup(db, groupId, { id: docRef.id, title: title.value.trim(), note: note.value.trim() }, note.value.trim(), "Mkeka Mpya");
      }
      showToast("Mkeka umetumwa!");
      closeModal();
    }
  }, [
    el("h3", { text: groupName ? `Mkeka • ${groupName}` : "Post Mkeka" }),
    title, bookie, code, odds, note, picks,
    el("button", { type: "submit", className: "btn btn-primary", text: "Tuma Mkeka" }),
    el("button", { type: "button", className: "btn btn-outline", text: "Ghairi", onClick: closeModal })
  ]));
}

function openCreateGroupModal(db) {
  const name = el("input", { type: "text", placeholder: "Jina la group", maxlength: 60 });
  const desc = el("textarea", { rows: 2, placeholder: "Maelezo mafupi...", maxlength: 300 });
  const cat = el("input", { type: "text", placeholder: "Aina / Ligi (mf. EPL)", maxlength: 40, value: "Premier League" });
  openModal(el("form", {
    className: "stack-form",
    onSubmit: async (e) => {
      e.preventDefault();
      if (!name.value.trim() || !state.user) return showToast("Andika jina la group.");
      const docRef = await addDoc(collection(db, "groups"), {
        creatorId: state.user.uid,
        name: name.value.trim().slice(0, 60),
        description: desc.value.trim().slice(0, 300),
        category: (cat.value.trim() || "Jumla").slice(0, 40),
        inviteCode: genInviteCode(),
        memberUids: [state.user.uid],
        membersCount: 1,
        visibility: "PUBLIC",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      closeModal();
      showToast("Group limeundwa!");
      openGroup(db, docRef.id);
    }
  }, [
    el("h3", { text: "Unda Group Jipya" }),
    name, desc, cat,
    el("button", { type: "submit", className: "btn btn-primary", text: "Tengeneza" }),
    el("button", { type: "button", className: "btn btn-outline", text: "Ghairi", onClick: closeModal })
  ]));
}

function openJoinCodeModal(db) {
  const input = el("input", { type: "text", placeholder: "Kodi (mf. ODDS-AB12CD) au link" });
  openModal(el("form", {
    className: "stack-form",
    onSubmit: async (e) => {
      e.preventDefault();
      const raw = input.value.trim();
      const token = raw.includes("/join/") ? raw.split("/join/").pop().split("?")[0].trim() : raw;
      if (!token || !state.user) return;
      const snap = await getDocs(query(collection(db, "groups"), where("visibility", "==", "PUBLIC")));
      const target = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .find((g) => (g.inviteCode || "").toLowerCase() === token.toLowerCase() || g.id === token);
      if (!target) return showToast("Hakuna group lenye kodi hiyo.");
      await runTransaction(db, async (tx) => {
        const ref = doc(db, "groups", target.id);
        const gs = await tx.get(ref);
        const list = [...(gs.data()?.memberUids || [])];
        if (!list.includes(state.user.uid) && list.length < 200) {
          list.push(state.user.uid);
          tx.update(ref, { memberUids: list, membersCount: list.length, updatedAt: serverTimestamp() });
        }
      });
      closeModal();
      showToast(`Umejiunga na ${target.name}!`);
      openGroup(db, target.id);
    }
  }, [
    el("h3", { text: "Jiunge kwa Kodi / Link" }),
    input,
    el("button", { type: "submit", className: "btn btn-primary", text: "Jiunge" }),
    el("button", { type: "button", className: "btn btn-outline", text: "Ghairi", onClick: closeModal })
  ]));
}

function openCreatePollModal(db) {
  const grp = currentGroup();
  if (!grp) return;
  const q = el("input", { type: "text", placeholder: "Swali la kura", maxlength: 140 });
  const o1 = el("input", { type: "text", placeholder: "Chaguo 1", maxlength: 60 });
  const o2 = el("input", { type: "text", placeholder: "Chaguo 2", maxlength: 60 });
  const o3 = el("input", { type: "text", placeholder: "Chaguo 3 (hiari)", maxlength: 60 });
  openModal(el("form", {
    className: "stack-form",
    onSubmit: async (e) => {
      e.preventDefault();
      const opts = [o1.value, o2.value, o3.value].map((x) => x.trim()).filter(Boolean);
      if (!q.value.trim() || opts.length < 2 || !state.user) return showToast("Weka swali na machaguo angalau 2.");
      await addDoc(collection(db, "groups", grp.id, "polls"), {
        groupId: grp.id,
        userId: state.user.uid,
        authorName: displayName(),
        question: q.value.trim().slice(0, 140),
        options: opts.slice(0, 4),
        votesByUser: {},
        visibility: "PUBLIC",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      closeModal();
      showToast("Kura imeundwa!");
    }
  }, [
    el("h3", { text: "Unda Kura" }),
    q, o1, o2, o3,
    el("button", { type: "submit", className: "btn btn-primary", text: "Unda" }),
    el("button", { type: "button", className: "btn btn-outline", text: "Ghairi", onClick: closeModal })
  ]));
}

boot();
