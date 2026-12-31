# Provperiodens mejl

Webbappen tar emot engångskoder från backend och skickar dem till adressen som ska bekräftas. Den hanterar även kvittenser för ansökningsaviseringar. När en befintlig implementering uppdateras behöver dess skriptegenskaper och implementeringsadress bevaras.

- Sätt `SENDER_DIGEST` i Google Apps Scripts skriptegenskaper till SHA-256 av serverns befintliga avsändarnyckel, kodad som gemena hexadecimala tecken. Använd nyckelns text utan avslutande radbrytning.
- Sätt `TRIAL_MAIL_TOKEN` på backend till nyckeln och `TRIAL_MAIL_URL` till webbappens HTTPS-adress som slutar på `/exec`. Spara nyckeln i serverns privata konfiguration.
- På CX23 används `VITE_API_BASE_URL=/api` när frontend byggs. Då går både mejlbekräftelse och passregistrering via webbplatsens egen domän.
