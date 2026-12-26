# TrackVibe

App de rotas de bike e caminhada: GPS ao vivo, cronômetro com pausa, rota por KMZ ou rota livre, perfil de elevação, histórico em GeoJSON e vídeo do percurso para compartilhar.

Desenvolvido por **ERICK CESAR**.

## Usar
- **No navegador:** https://erkcsr.github.io/TrackVibe/
- **App Android:** baixe o `TrackVibe.apk` em [Releases](https://github.com/ErkCsr/TrackVibe/releases/tag/apk-latest) e instale no celular (permita "instalar apps desconhecidos" para o navegador ou o gerenciador de arquivos).

## Como o APK é gerado
Cada envio para a branch `main` roda o workflow **Gerar APK Android** (`.github/workflows/android.yml`):
1. copia `index.html`, `vendor/` e `icons/` para `www/`;
2. cria o projeto Android com Capacitor e gera ícone e tela de abertura a partir de `assets/`;
3. adiciona as permissões de GPS em segundo plano e assina com a chave guardada nos secrets `TRACKVIBE_KEYSTORE_B64` e `TRACKVIBE_KEYSTORE_PASSWORD` (sem os secrets, gera um APK de depuração);
4. compila e publica o `TrackVibe.apk` na Release `apk-latest`.

Com os secrets configurados, a assinatura é sempre a mesma e uma versão nova instala por cima da antiga sem apagar o histórico. A chave nunca fica no repositório.

## Estrutura
- `index.html` — o app inteiro (HTML, CSS e JS num arquivo só)
- `vendor/` — Leaflet e JSZip locais (o app abre sem internet; mapa, elevação e vídeo precisam dela)
- `assets/` — imagens-fonte do ícone e da tela de abertura
- `scripts/` — montagem do `www/` e ajustes do projeto Android
