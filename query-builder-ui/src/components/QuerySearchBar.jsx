import { useState } from 'react';
import { Search, ArrowUp, LoaderCircle } from 'lucide-react';
export default function QuerySearchBar({onGenerate, loading}) {
  const [question,setQuestion]=useState('');
  return <form className="minimal-search" onSubmit={e=>{e.preventDefault();const text=question.trim();if(!text||loading)return;onGenerate(text);setQuestion('');}}>
    <Search size={19} aria-hidden="true" />
    <input aria-label="Ask again" placeholder="Ask again" value={question} onChange={e=>setQuestion(e.target.value)} disabled={loading}/>
    <button type="submit" aria-label="Submit question" disabled={loading||!question.trim()}>{loading?<LoaderCircle size={18} className="spin"/>:<ArrowUp size={19}/>}</button>
  </form>;
}
