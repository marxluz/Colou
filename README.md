# Figurinhas Fáceis

App Android para criar figurinhas do WhatsApp, normais e animadas, de um jeito fácil.

- Figurinha de foto: zoom e posição com os dedos, formatos (redonda, coração, estrela...), contorno, texto colorido, fundo e borracha.
- Figurinha animada: foto com efeito (pulsar, balançar, girar, dançar...) ou trecho de vídeo/GIF.
- Manda os pacotes direto pro WhatsApp.
- Atualiza pelo próprio app: ele procura versões novas na pasta `update/` deste repositório.

## Baixar

Baixe [`update/FigurinhasFaceis.apk`](update/FigurinhasFaceis.apk) e abra no celular.

## Compilar

Precisa do Android SDK (plataforma 34) e Gradle 8.14:

```
gradle assembleDebug
```

O app é assinado com uma chave que fica fora do repositório (`keystore/debug.keystore`).
Para publicar uma atualização: aumente `versionCode` em `app/build.gradle`, compile, troque `update/FigurinhasFaceis.apk` e coloque o mesmo número em `update/version.json`.
