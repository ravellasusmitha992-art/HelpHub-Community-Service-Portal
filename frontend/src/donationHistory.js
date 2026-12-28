const normalize = value => String(value ?? '').trim().toLowerCase();

export function donationHistory(donations, {status='ALL',type='ALL',query=''} = {}) {
  const search = normalize(query);
  return donations.filter(row =>
    (status==='ALL' || (row.status||'PENDING')===status)
      && (type==='ALL' || row.donationType===type)
      && (!search || [row.id,row.donationType,row.itemOrAmount,row.status].some(value=>normalize(value).includes(search)))
  ).sort((a,b) => {
    const date = (Date.parse(b.createdAt)||0) - (Date.parse(a.createdAt)||0);
    return date || (Number(b.id)||0)-(Number(a.id)||0);
  });
}

export function csvField(value) {
  let text = String(value ?? '');
  if (/^[\s\uFEFF]*[=+\-@]/.test(text) || /^[\t\r\n]/.test(text)) text = "'" + text;
  return '"' + text.replaceAll('"','""') + '"';
}

export function donationCsv(rows) {
  const headings = ['Reference','Type','Item or amount','Status','Date','Campaign'];
  const records = rows.map(row=>[row.id,row.donationType,row.itemOrAmount,row.status||'PENDING',row.createdAt,row.campaignId]);
  return [headings,...records].map(row=>row.map(csvField).join(',')).join('\r\n')+'\r\n';
}
