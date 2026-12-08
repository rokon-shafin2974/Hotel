const TOKEN_KEY='staywise.session';
export const session={get(){try{return JSON.parse(localStorage.getItem(TOKEN_KEY)||'null')}catch{return null}},set(value){localStorage.setItem(TOKEN_KEY,JSON.stringify(value))},clear(){localStorage.removeItem(TOKEN_KEY)}};
export async function api(path,{method='GET',body,query,auth=true}={}){
  const url=new URL(path,location.origin);if(query)Object.entries(query).forEach(([k,v])=>{if(v!==''&&v!=null)url.searchParams.set(k,v)});
  const headers={'Accept':'application/json'};if(body!==undefined)headers['Content-Type']='application/json';if(auth&&session.get()?.token)headers.Authorization=`Bearer ${session.get().token}`;
  let response;try{response=await fetch(url,{method,headers,body:body===undefined?undefined:JSON.stringify(body)})}catch{throw new Error('Could not reach the hotel server. Check that it is running and try again.')}
  if(response.status===204)return null;const type=response.headers.get('content-type')||'';const data=type.includes('json')?await response.json():await response.text();
  if(!response.ok){if(response.status===401&&auth){session.clear();if(!location.pathname.includes('public'))location.reload()}if(response.status===403)throw new Error(data.message||'Your role does not have permission to do that.');throw new Error(data.message||data.error||`Request failed (${response.status})`)}return data;
}
export const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
export const money=n=>new Intl.NumberFormat(undefined,{style:'currency',currency:'BDT'}).format(Number(n||0));
