# Wideo w Cloudflare Stream (podpisane linki)

Filmy z płatnych lekcji leżą w Cloudflare Stream z włączonym wymogiem **podpisanych linków**.
Sam identyfikator filmu nic nie daje: odtwarzacz dostaje adres z tokenem, który backend generuje
dopiero po sprawdzeniu, że użytkownik ma dostęp do lekcji (kupiony kurs, darmowa lekcja albo admin).
Token jest ważny `CLOUDFLARE_STREAM_TOKEN_TTL_MINUTES` minut (domyślnie 120), więc skopiowany link
po tym czasie przestaje działać.

Bez konfiguracji Cloudflare aplikacja działa normalnie: lekcje mogą mieć zwykły link do wideo
(pole „Link do pliku wideo”), a lekcje z filmem z Cloudflare pokazują komunikat, że wideo jest niedostępne.

## Koszt

Cloudflare Stream nie ma darmowego pakietu: 5 USD miesięcznie za każde 1000 minut przechowywanych
filmów (płatne z góry) + 1 USD za 1000 obejrzanych minut. Wgrywanie i kodowanie jest darmowe.
Aktualny cennik: https://developers.cloudflare.com/stream/pricing/

## Konfiguracja krok po kroku

1. **Konto.** Załóż konto na https://dash.cloudflare.com/sign-up (domena nie jest potrzebna).
   W menu po lewej wybierz **Stream** i wykup plan (najmniejszy: 1000 minut).
2. **Account ID.** Na stronie głównej Dashboardu (albo w Stream) w prawej kolumnie jest **Account ID**.
   To wartość `CLOUDFLARE_ACCOUNT_ID`.
3. **Token API.** Prawy górny róg → ikona profilu → **My Profile → API Tokens → Create Token →
   Create Custom Token**. Nazwa np. „Fraktal Stream”, uprawnienie: **Account → Stream → Edit**,
   konto: Twoje. Zapisz token: to `CLOUDFLARE_API_TOKEN` (pokazuje się tylko raz).
4. **Wgraj film.** Stream → **Upload** (przeciągnij plik). Po wgraniu kliknij film i skopiuj
   **Video ID** (32 znaki, np. `ea95132c15732412d22c1476fa83f27a`).
5. **Kod klienta.** W szczegółach filmu, w zakładce z kodem do osadzenia (Embed) jest adres
   `https://customer-XXXX.cloudflarestream.com/...`. Fragment `XXXX` to `CLOUDFLARE_STREAM_CUSTOMER_CODE`
   (można też wkleić cały adres `customer-XXXX.cloudflarestream.com`).
6. **Klucz podpisujący** (jednorazowo). Dashboard nie ma na to przycisku, więc wywołaj API.
   W PowerShellu (Windows 10/11 ma wbudowany `curl.exe`):

   ```powershell
   curl.exe -X POST "https://api.cloudflare.com/client/v4/accounts/TWOJE_ACCOUNT_ID/stream/keys" -H "Authorization: Bearer TWOJ_TOKEN_API"
   ```

   W odpowiedzi są pola `"id"` i `"jwk"`. Wartość `id` to `CLOUDFLARE_STREAM_SIGNING_KEY_ID`,
   a długi tekst z `jwk` (bez cudzysłowów) to `CLOUDFLARE_STREAM_SIGNING_KEY`.
   Cloudflare pokazuje klucz tylko raz: zapisz go w bezpiecznym miejscu.
7. **Zmienne środowiskowe.** W IntelliJ: Run → Edit Configurations → konfiguracja backendu →
   Environment variables. Dodaj:

   ```
   CLOUDFLARE_ACCOUNT_ID=...
   CLOUDFLARE_API_TOKEN=...
   CLOUDFLARE_STREAM_CUSTOMER_CODE=...
   CLOUDFLARE_STREAM_SIGNING_KEY_ID=...
   CLOUDFLARE_STREAM_SIGNING_KEY=...
   ```

   Opcjonalnie `CLOUDFLARE_STREAM_TOKEN_TTL_MINUTES` (domyślnie 120, maks. 1440).
8. **Przypisz film do lekcji.** Panel admina → kurs → rozdział → lekcja → **Edytuj** →
   „Źródło wideo: Cloudflare Stream” → wklej Video ID (albo cały link z Cloudflare) → Zapisz.
   Backend sprawdzi film w Cloudflare, pobierze jego długość i **sam włączy** dla niego wymóg
   podpisanych linków (od tej chwili publiczny link z Cloudflare przestaje działać).

## Jak to działa

- `PUT /api/admin/lessons/{id}` z `videoProvider=CLOUDFLARE_STREAM` i `videoAssetId` zapisuje film
  jako główny materiał wideo lekcji. Z tokenem API backend sprawdza film i ustawia
  `requireSignedURLs=true`. Film jeszcze w przetwarzaniu ma status `PROCESSING`; stan jest
  odświeżany przy otwarciu lekcji.
- `GET /api/lessons/{id}/play` i `GET /api/lessons/{id}/materials` po sprawdzeniu dostępu zwracają
  w `primaryVideo.url` adres `https://customer-XXXX.cloudflarestream.com/<TOKEN>/iframe`.
- Token jest podpisywany lokalnie kluczem (RS256), bez zapytania do Cloudflare.
  Bez klucza, ale z tokenem API, backend pobiera token z API Cloudflare (ma ono limit zapytań,
  dlatego token dla filmu jest używany ponownie przez połowę ważności). To tryb na próbę.
- Bez żadnych zmiennych `primaryVideo.url` dla filmów z Cloudflare jest pusty.
