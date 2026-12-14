QueryAI 2.0 incremental UI patch
Extract into C:\workspace\query-builder (not query-builder-ui).
Replaces only query-builder-ui/src/App.jsx, src/components/QueryResult.jsx, src/index.css.
No new dependencies, no backend changes. Existing hook, API client, search autocomplete, Vite config unchanged.
Validation: Babel syntax and icon exports checked. Vite build blocked in Linux by Windows-only native dependencies in baseline archive. Run npm.cmd run build on Windows and test against your backend.
Smoke tests: connection refresh, sample/autocomplete, generation, follow-up, history, copy SQL, diagnostics, rejected request, clarification, new chat, navigation during generation, mobile layout.
Results and Insights are explicitly unavailable until backend support. Analytics counts only current chat. Trace explorer displays latest response diagnostics, not stage traces.
