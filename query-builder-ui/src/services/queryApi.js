async function api(path, options = {}) {
    const response = await fetch(`/api${path}`, options);
    const body = await response.text();
    let data;
    try { data = JSON.parse(body); } catch { data = null; }
    if (!response.ok) throw new Error(data?.message || data?.detail || `Backend returned HTTP ${response.status}`);
    if (data === null) throw new Error("Backend returned an invalid JSON response.");
    return data;
}
export function getMetadataCount() {
    return api("/metadata/count", {signal: AbortSignal.timeout(15000)});
}
export async function generateQuery(conversationId, question) {
    const data = await api("/conversation/generate", {
        method: "POST", headers: {"Content-Type": "application/json"},
        body: JSON.stringify({conversationId, question}), signal: AbortSignal.timeout(300000)
    });
    if (typeof data.conversationId !== "string" || (!data.result && !data.clarification)) {
        throw new Error("Unexpected conversation API response.");
    }
    return data;
}
