export const registrationRoles = {
  USER: {title:'Request help', description:'Find support for everyday needs.'},
  VOLUNTEER: {title:'Volunteer', description:'Give time to meaningful local work.'},
  DONOR: {title:'Donate', description:'Give resources and follow their progress.'},
  NGO: {title:'Organization', description:'Coordinate campaigns and assistance.'}
};
export function publicRoute(hash=''){
  const [page,role] = String(hash).replace(/^#/,'').split('/');
  if(page==='login')return {page:'login',role:'USER'};
  if(page==='register')return {page:'register',role:Object.hasOwn(registrationRoles,role)?role:'USER'};
  return {page:'home',role:'USER'};
}
export function registrationError({fullName,email,password,confirm,role}){
  if(!String(fullName??'').trim())return 'Enter your full name.';
  if(!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(String(email??'').trim()))return 'Enter a valid email address.';
  if(typeof password!=='string'||password.length<8||new TextEncoder().encode(password).length>72)return 'Use at least 8 characters and at most 72 UTF-8 bytes.';
  if(password!==confirm)return 'Passwords do not match.';
  if(!Object.hasOwn(registrationRoles,role))return 'Choose a valid account type.';
  return '';
}
