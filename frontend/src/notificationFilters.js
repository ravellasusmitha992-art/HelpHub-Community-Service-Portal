const normalize=value=>String(value??'').trim().toLowerCase();

export function visibleNotifications(rows,{status='ALL',query=''}={}){
  const term=normalize(query);
  return rows.filter(row=>{
    const eligible=status==='ALL'||(status==='UNREAD'&&!row.read)||(status==='READ'&&row.read);
    return eligible&&(!term||[row.title,row.message].some(value=>normalize(value).includes(term)));
  }).sort((a,b)=>(Date.parse(b.createdAt)||0)-(Date.parse(a.createdAt)||0)||(Number(b.id)||0)-(Number(a.id)||0));
}
