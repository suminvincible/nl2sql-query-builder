import { useState, useEffect, useRef } from "react";
import { getMetadataCount, generateQuery } from "../services/queryApi";
export function useConversation() {
    const [conversationId, setConversationId] = useState(null);
    const [messages, setMessages] = useState([]);
    const [result, setResult] = useState(null);
    const [count, setCount] = useState(null);
    const [connection, setConnection] = useState("Checking");
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState("");
    const [copied, setCopied] = useState(false);
    const [seconds, setSeconds] = useState(0);
    const [lastQuestion, setLastQuestion] = useState("");
    const [rewrittenQuestion, setRewrittenQuestion] = useState("");
    const [clarification, setClarification] = useState("");
    const [chatKey, setChatKey] = useState(0);
    const pending = useRef(false);
    const refreshing = useRef(false);
    async function refresh() {
        if (refreshing.current) return;
        refreshing.current = true;
        setConnection("Checking");
        try {
            const data = await getMetadataCount();
            const n = typeof data === "number" ? data : data.count ?? data.totalTables ?? data.total ?? data.totalCount;
            setCount(typeof n === "number" ? n : null);
            setConnection("Connected");
        } catch { setConnection("Unavailable"); setCount(null); }
        finally { refreshing.current = false; }
    }
    useEffect(() => { refresh(); }, []);
    useEffect(() => {
        if (!busy) return;
        const start = Date.now();
        const timer = setInterval(() => setSeconds(Math.floor((Date.now() - start) / 1000)), 1000);
        return () => clearInterval(timer);
    }, [busy]);
    async function generate(question) {
        const text = typeof question === "string" ? question.trim() : "";
        if (!text || pending.current) return;
        if (text.length > 2000) { setError("Question must not exceed 2000 characters."); return; }
        pending.current = true;
        setBusy(true); setSeconds(0); setError(""); setResult(null); setCopied(false);
        setLastQuestion(text); setRewrittenQuestion(""); setClarification("");
        try {
            const data = await generateQuery(conversationId, text);
            setConversationId(data.conversationId);
            setRewrittenQuestion(data.rewrittenQuestion || "");
            setClarification(data.clarification || "");
            setResult(data.result ?? null);
            setMessages(previous => [...previous, {...data, question: data.originalQuestion || text}]);
        } catch (e) {
            setError(e.name === "TimeoutError" ? "Request timed out. The backend may still be processing; check its logs before retrying." : e.message || "Request failed.");
        } finally { pending.current = false; setBusy(false); }
    }
    function startNewChat() {
        if (pending.current) return;
        setConversationId(null); setMessages([]); setResult(null); setError("");
        setRewrittenQuestion(""); setClarification(""); setLastQuestion(""); setCopied(false); setSeconds(0);
        setChatKey(k => k + 1);
    }
    async function copy() {
        if (!result?.sql) return;
        try { await navigator.clipboard.writeText(result.sql); setCopied(true); }
        catch { setError("Clipboard unavailable. Copy the SQL manually."); }
    }
    return {result, count, connection, busy, error, copied, seconds, lastQuestion, rewrittenQuestion, clarification, messages, chatKey, refresh, generate, startNewChat, copy};
}
