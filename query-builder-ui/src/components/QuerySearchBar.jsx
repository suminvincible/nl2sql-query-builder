
import { useState } from "react";
import { Autocomplete, TextField } from "@mui/material";
import { Search, Sparkles, LoaderCircle } from "lucide-react";

export default function QuerySearchBar({
                                           onGenerate,
                                           loading,
                                           suggestions = [],
                                           seconds = 0
                                       }) {
    const [question, setQuestion] = useState("");

    function submit(value) {
        const text = value?.trim();

        if (!text || text.length > 2000 || loading) return;

        setQuestion(text);
        onGenerate(text);
    }

    return (
        <div className="query-search">
            <div className="search-field">
                <Search size={21} className="search-icon" />

                <Autocomplete
                    freeSolo
                    fullWidth
                    openOnFocus
                    forcePopupIcon
                    autoHighlight={false}
                    disabled={loading}
                    options={suggestions}
                    inputValue={question}
                    onInputChange={(_, value) => {
                        setQuestion(value.slice(0, 2000));
                    }}
                    onChange={(_, value) => {
                        if (typeof value === "string") {
                            submit(value);
                        }
                    }}
                    renderInput={(params) => (
                        <TextField
                            {...params}
                            placeholder="Ask anything about your database..."
                            inputProps={{
                                ...params.inputProps,
                                maxLength: 2000,
                                "aria-label": "Natural language query"
                            }}
                            sx={{
                                "& .MuiOutlinedInput-notchedOutline": {
                                    border: "none"
                                },
                                "& .MuiOutlinedInput-root": {
                                    minHeight: 58
                                },
                                "& input": {
                                    fontSize: "15px"
                                }
                            }}
                        />
                    )}
                />
            </div>

            <div className="search-actions">
                <small>{question.length}/2000 characters</small>

                <button
                    className="primary-button"
                    disabled={loading || !question.trim()}
                    onClick={() => submit(question)}
                >
                    {loading
                        ? <LoaderCircle size={18} className="spin" />
                        : <Sparkles size={18} />
                    }

                    {loading
                        ? `Generating... ${seconds}s`
                        : "Generate SQL"
                    }
                </button>
            </div>

            <div className="suggestion-area">
                <span className="eyebrow">TRY A SAMPLE QUESTION</span>

                <div className="suggestion-list">
                    {suggestions.slice(0, 3).map(sample => (
                        <button
                            key={sample}
                            disabled={loading}
                            onClick={() => submit(sample)}
                        >
                            <Sparkles size={14} />
                            {sample}
                        </button>
                    ))}
                </div>
            </div>
        </div>
    );
}
