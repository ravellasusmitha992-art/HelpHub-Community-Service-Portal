const normalize=value=>String(value??'').trim().toLowerCase();

const dateFormatOptions={day:'2-digit',month:'short',year:'numeric',hour:'numeric',minute:'2-digit',hour12:true};
const defaultDateFormatter=new Intl.DateTimeFormat('en-GB',dateFormatOptions);

export function formatNotificationDate(value,timeZone){
  if(value===null||value===undefined||value==='')return 'Date unavailable';
  const parsed=value instanceof Date?value.getTime():Date.parse(value);
  if(!Number.isFinite(parsed))return 'Date unavailable';
  const formatter=timeZone?new Intl.DateTimeFormat('en-GB',{...dateFormatOptions,timeZone}):defaultDateFormatter;
  return formatter.format(new Date(parsed)).replace(/\bam\b|\bpm\b/gi,match=>match.toUpperCase());
}

export function visibleNotifications(rows,{status='ALL',query=''}={}){
  const term=normalize(query);
  return rows.filter(row=>{
    const eligible=status==='ALL'||(status==='UNREAD'&&!row.read)||(status==='READ'&&row.read);
    return eligible&&(!term||[row.title,row.message].some(value=>normalize(value).includes(term)));
  }).sort((a,b)=>(Date.parse(b.createdAt)||0)-(Date.parse(a.createdAt)||0)||(Number(b.id)||0)-(Number(a.id)||0));
}
