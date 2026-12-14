import TokenAnalytics from "./components/TokenAnalytics";
import { useState, useEffect, useRef } from 'react';
import { Database, LayoutDashboard, History, Layers, Activity, Settings, Plus, RefreshCw, ShieldCheck, Code2, AlertCircle, Menu, X, BarChart3 } from 'lucide-react';
import QuerySearchBar from './components/QuerySearchBar';
import QueryResult from './components/QueryResult';
import { useConversation } from './hooks/useConversation';
const pages = [['Workspace', LayoutDashboard], ['History', History], ['Schema catalog', Layers], ['Analytics', BarChart3], ['Trace explorer', Activity], ['Settings', Settings]];
export default function App() {
  const c = useConversation();
  const [page, setPage] = useState('Workspace');
  const [menu, setMenu] = useState(false);
  const [statsOpen,setStatsOpen]=useState(false);
  const latest = useRef(null);
  const [attempt, setAttempt] = useState(null);
  const submit = question => {
    if (c.busy) return;
    setAttempt({ question, previousCount: c.messages.length });
    c.generate(question);
  };
  const pendingTurn = attempt && attempt.previousCount === c.messages.length;
  useEffect(() => {
    if (page !== 'Workspace') return;
    const target = latest.current;
    const container = target?.closest('.chat-scroll');
    if (container && target) {
      container.scrollTop += target.getBoundingClientRect().top
        - container.getBoundingClientRect().top - container.clientTop;
    }
  }, [page, c.messages.length, c.busy, c.clarification, c.error, c.chatKey]);
  const navigate = p => {
    setPage(p);
    setMenu(false);
  };
  const newChat = () => {
    setAttempt(null);
    setStatsOpen(false);
    c.startNewChat();
    navigate('Workspace');
  };
  return <div className="shell"><aside className={'sidebar ' + (menu ? 'open' : '')}><div className="brand"><div className="brand-mark"><Database size={21} /></div><div><strong>QueryAI</strong><small>Database workspace</small></div><button className="mobile icon-button" aria-label="Close menu" onClick={() => setMenu(false)}><X size={19} /></button></div><button className="new-chat" disabled={c.busy} onClick={newChat}><Plus size={17} /> New chat</button><div className="nav-label">WORKSPACE</div><nav aria-label="Main navigation">{pages.map(([p, Icon]) => <button key={p} className={'nav ' + (page === p ? 'active' : '')} aria-current={page === p ? 'page' : undefined} onClick={() => navigate(p)}><Icon size={17} />{p}{p === 'History' && c.messages.length > 0 && <span className="nav-count">{c.messages.length}</span>}</button>)}</nav><div className="sidebar-bottom"><ShieldCheck size={18} /><div><strong>Read-only workspace</strong><small>Explicit SQL execution</small></div></div></aside><main className={"main " + (page === "Workspace" ? "chat-main" : "")}><header className="topbar"><div className="row"><button className="mobile icon-button" aria-label="Open menu" onClick={() => setMenu(true)}><Menu size={20} /></button><span className="breadcrumb">QueryAI /</span><strong>{page}</strong></div><button className="connection" onClick={c.refresh} title="Refresh backend connection"><i className={'dot ' + (c.connection === 'Connected' ? 'online' : c.connection === 'Checking' ? 'checking' : 'offline')} />{c.connection}<RefreshCw size={14} className={c.connection === 'Checking' ? 'spin' : ''} /></button></header><div className={"content " + (page === "Workspace" ? "chat-content" : "")}>
 <div className="workspace-layout" hidden={page !== 'Workspace'}><div className="workspace-chat"><div className="workspace-heading"><h1>Workspace</h1><button className="stats-toggle secondary-button" onClick={()=>setStatsOpen(v=>!v)} aria-expanded={statsOpen}><Activity size={15}/> Stats</button></div>
 <div className="chat-scroll" role="region" aria-label="Conversation" tabIndex={0}>
 {c.messages.map((m,i) => { const isLatest = i === c.messages.length - 1 && !pendingTurn; return <article ref={isLatest ? latest : null} className="chat-turn" key={`${c.chatKey}-${i}`}><div className="question-bubble"><p>{m.question}</p></div>{m.clarification && <section className="panel clarification"><h2>Clarification needed</h2><p>{m.clarification}</p><p className="muted">Please restate your full question with the missing detail.</p></section>}{m.result && <QueryResult result={m.result} lastQuestion={m.question} rewrittenQuestion={m.rewrittenQuestion} compact copied={isLatest && c.copied} copy={isLatest ? c.copy : async () => { try { await navigator.clipboard.writeText(m.result.sql); } catch { window.alert('Clipboard unavailable. Copy the SQL manually.'); } }} />}</article>; })}
 {pendingTurn && <div ref={latest} className="question-bubble"><p>{attempt.question}</p></div>}
 {c.busy && <div className="notice" role="status"><RefreshCw className="spin" size={18} /><div><strong>Generating SQL</strong><p>Retrieving schema and validating the query…</p></div><span className="push">{c.seconds}s</span></div>}
 {c.error && <div className="notice error" role="alert"><AlertCircle size={19} />{c.error}</div>}
 {!c.messages.length && !pendingTurn && !c.busy && !c.error && <section className="empty"><Code2 size={28} /><h2>Your SQL will appear here</h2><p></p></section>}
 <div className="chat-end" />
 </div><section className="chat-composer"><QuerySearchBar key={c.chatKey} onGenerate={submit} loading={c.busy} /></section></div><aside className={"workspace-stats "+(statsOpen?"stats-open":"")} aria-label="Latest query statistics"><div className="stats-heading"><Activity size={17}/><h2>Query statistics</h2><button className="stats-toggle icon-button" aria-label="Close statistics" onClick={()=>setStatsOpen(false)}><X size={16}/></button></div><div className="stats-catalog"><span>Catalog tables</span><strong>{c.count?.toLocaleString() ?? "—"}</strong></div>{c.busy?<p className="muted">Generating · {c.seconds}s</p>:c.result?<QueryResult key={c.messages.length} result={c.result} diagnosticsOnly tabbedStats/>:<p className="muted">Statistics appear after generation.</p>}</aside></div>
 {page === 'History' && <><h1>Conversation history</h1><p className="muted">Current chat only. New chat clears this history.</p>{!c.messages.length && <section className="empty">No questions in this conversation yet.</section>}{[...c.messages].reverse().map((m, i) => <details className="panel history" key={c.messages.length - i}><summary>{m.question}</summary>{m.followUp && <p>Resolved: {m.rewrittenQuestion}</p>}{m.clarification && <p>{m.clarification}</p>}{m.result?.sql && <pre>{m.result.sql}</pre>}{m.result?.explanation && <p>{m.result.explanation}</p>}</details>)}</>}
 {page === 'Schema catalog' && <><h1>Schema catalog</h1><p className="muted">Catalog information from the existing metadata count API.</p><section className="panel"><div className="eyebrow">DISCOVERED TABLES</div><div className="big">{c.count === null ? '—' : c.count.toLocaleString()}</div><button className="secondary-button" onClick={c.refresh}><RefreshCw size={15} /> Refresh</button></section>{c.result && <section className="panel"><h2>Latest retrieved tables</h2><div className="tags">{(c.result.retrievedTables || []).map(t => <span key={t}>{t}</span>)}</div></section>}</>}
 {page === 'Trace explorer' && <><h1>Query diagnostics</h1><p className="muted">Latest response diagnostics. Stage-level tracing is planned.</p>{c.result ? <QueryResult {...c} diagnosticsOnly /> : <section className="empty">Generate a query to inspect its diagnostics.</section>}</>}
 {page === 'Analytics' && <><h1>Analytics</h1><p className="muted">Current conversation summary · not historical analytics</p><div className="summary-grid">{[['Responses', c.messages.length], ['Answerable', c.messages.filter(m => m.result?.answerable === true).length], ['Rejected', c.messages.filter(m => m.result?.answerable === false).length]].map(([label, value]) => <section className="panel" key={label}><div className="eyebrow">{label}</div><div className="big">{value}</div></section>)}</div><TokenAnalytics /></>}
 {page === 'Settings' && <><h1>Application information</h1><section className="panel"><h2>Current integration</h2>{[['Target', 'MySQL'], ['Vector store', 'PGVector'], ['Metadata', 'MongoDB'], ['Model runtime', 'Ollama'], ['API proxy', '/api → localhost:8081'], ['Execution', 'Read-only · 500 rows']].map(([k, v]) => <div className="detail-row" key={k}><span>{k}</span><strong>{v}</strong></div>)}</section></>}
 </div><footer>QueryAI <span>Natural language · SQL · Validation</span></footer></main></div>;
}
