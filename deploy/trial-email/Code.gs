// Store the SHA-256 hex digest of TRIAL_MAIL_TOKEN in the SENDER_DIGEST script property.
const SENDER_DIGEST = PropertiesService.getScriptProperties().getProperty('SENDER_DIGEST');
const RECIPIENT = 'info.musclefocus@gmail.com';

function doPost(event) {
  const json = value => ContentService.createTextOutput(JSON.stringify(value))
    .setMimeType(ContentService.MimeType.JSON);
  const body = event && event.postData && event.postData.contents;
  if (!body || body.length > 512) return json({ok: false});
  let request;
  try { request = JSON.parse(body); } catch (error) { return json({ok: false}); }
  if (!request ||
      typeof request.token !== 'string' || !/^[0-9a-f]{64}$/.test(request.token)) {
    return json({ok: false});
  }
  const hash = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, request.token)
    .map(byte => (byte & 255).toString(16).padStart(2, '0')).join('');
  if (hash !== SENDER_DIGEST) return json({ok: false});
  if (request.type === 'trial_verification') {
    if (typeof request.email !== 'string' || request.email.length > 254 ||
        !/^[^\s@,;<>]+@[^\s@,;<>]+\.[^\s@,;<>]+$/.test(request.email) ||
        typeof request.code !== 'string' || !/^\d{8}$/.test(request.code)) return json({ok: false});
    MailApp.sendEmail(request.email, 'Bekräfta din e-post hos Muscle & Focus',
      'Din engångskod är ' + request.code + '. Ange den i provperiodens guide inom 15 minuter. Om du inte har begärt koden kan du bortse från mejlet.');
    return json({ok: true});
  }
  if (!Number.isSafeInteger(request.id) || request.id < 25) return json({ok: false});
  const lock = LockService.getScriptLock();
  lock.waitLock(20000);
  try {
    const properties = PropertiesService.getScriptProperties();
    const key = 'sent_' + request.id;
    if (properties.getProperty(key)) return json({ok: true, id: request.id, status: 'already_sent'});
    if (request.id === 25) return json({ok: false, id: 25, status: 'test_marker_missing'});
    MailApp.sendEmail(RECIPIENT, 'Muscle & Focus – Ny ansökan nr ' + request.id,
      'Ansökan nr ' + request.id + ' har sparats på CX23. Du hittar den i webbplatsens administration.');
    properties.setProperty(key, '1');
    return json({ok: true, id: request.id, status: 'sent'});
  } finally {
    lock.releaseLock();
  }
}
