# MapaIMD — localização indoor para Android

Plano de desenvolvimento de um aplicativo Android em Kotlin para estimar e acompanhar a posição de um dispositivo dentro de um prédio. A primeira versão cobre **um único andar**, descrito por uma planta 2D em coordenadas métricas `(x, y)`. O projeto evoluirá de um scanner Wi-Fi para localização por sinais, sensores e restrições físicas da planta.

> **Estado atual (15/10/2026):** as Fases 0, 2, 4 e 5 têm implementação, a Fase 1 tem o scanner funcional e a Fase 3 tem uma planta provisória desenhável. O aplicativo oferece as abas **Scanner**, **Logs**, **APs**, **Planta** e **Mapa**. O Mapa usa trilateração RSSI quando há pelo menos três APs cadastrados, recentes e fora de uma mesma linha; com dois APs, mostra apenas o centro ponderado indicativo. A precisão física e a correção por paredes ainda não foram medidas ou implementadas.

## Escopo e princípios

- Identificar pontos de acesso (APs) pelo **BSSID**, medir RSSI e frequência, e informar suporte a Wi-Fi RTT quando o dispositivo e o AP permitirem.
- Cadastrar a posição física dos APs em metros; desenhar a planta e a posição estimada no Canvas do Jetpack Compose.
- Experimentar trilateração/multilateração, fingerprinting Wi-Fi, PDR (deslocamento por passos e orientação), fusão de estimativas e map matching.
- Tratar cada estimativa como incerta: registrar método, horário, quantidade de APs, qualidade das medições e erro aproximado. Não prometer precisão sem medição física.
- Manter os algoritmos matemáticos em Kotlin puro, sem dependência de `Context`, `Activity`, `Composable` ou classes das APIs de sensores/Wi-Fi. Adaptadores Android convertem leituras em modelos do domínio.
- Priorizar APIs Android oficiais, pedir apenas permissões necessárias e oferecer fallback quando hardware, permissões ou leituras não estiverem disponíveis.

## Estado do projeto e tecnologias

O projeto tem o módulo `app`, `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`, namespace/application ID `com.project.mapaIMD` e compatibilidade de código Java 11. O AGP 9.4 compila Kotlin de forma integrada, sem o antigo plugin `kotlin-android`. A configuração inclui Compose Compiler, Compose BOM, Material 3, Activity Compose, AndroidX Core, Lifecycle ViewModel/Compose, Coroutines, Room e KSP. A `MainActivity` oferece cinco abas Compose; cada tela usa ViewModel e observa estado por `StateFlow`. O manifesto declara as permissões Wi-Fi. O banco Room persiste APs conhecidos, sessões de scan, leituras, a numeração dos APs observados, o desenho da planta e os parâmetros RSSI do ambiente.

**Validação da Fase 0 (15/10/2026):** `:app:assembleDebug` concluído com sucesso. A solicitação de permissão em tempo de execução, as leituras Wi-Fi e o teste em aparelho físico fazem parte da Fase 1.

**Validação da Fase 1 (15/10/2026):** `:app:assembleDebug` e `:app:lintDebug` concluídos com sucesso. O app foi instalado no Samsung SM_G996U conectado e a interface exibiu 28 APs após uma varredura real. Os fluxos de permissão negada, Wi-Fi desligado e localização desligada ainda precisam de teste físico.

**Validação da Fase 2 (15/10/2026):** compilação e Lint concluídos; teste instrumentado `DatabaseFlowTest` passou no aparelho conectado. O teste verifica que um BSSID mantém o mesmo número nos logs, que o cadastro pode ser editado e removido e que a exclusão do cadastro não apaga o histórico. O comando padrão `connectedDebugAndroidTest` não conseguiu obter um componente do Google Maven por falha de DNS; o APK de testes foi compilado offline e executado diretamente pelo Android Test Runner. A versão atual foi instalada e aberta no aparelho. A aba Logs exibiu um scan real com 28 leituras, e sua expansão mostrou os números `AP #0001`, `AP #0002` etc.

**Validação parcial da Fase 3 (15/10/2026):** `:app:assembleDebug`, `:app:testDebugUnitTest` e `:app:lintDebug` passaram; os dois testes instrumentados do banco passaram no Samsung SM_G996U. A versão com planta provisória abriu no aparelho, exibiu dois APs cadastrados e salvou dois trechos desenhados. A migração Room 1 → 2 preservou os 8 scans, 500 leituras e 2 APs que existiam antes da atualização. A área de trabalho, paredes e portas usam coordenadas em metros; ainda não há salas/corredores semânticos nem posição estimada.

**Validação da Fase 4 (15/10/2026):** compilação, testes unitários do modelo RSSI e Lint passaram; os três testes instrumentados do banco passaram no Samsung SM_G996U. A migração Room 2 → 3 preservou os 2 APs e 2 trechos da planta; os scans cresceram de 9 para 10 após o teste físico. A aba Mapa ocultou uma leitura com mais de 2 minutos. Um scan novo encontrou 33 BSSIDs, mas apenas um tinha coordenada cadastrada; a tela mostrou sua distância e deixou a posição indisponível, como previsto. A visualização de posição com dois ou mais APs foi verificada em teste unitário, ainda não com medições físicas calibradas.

**Validação da Fase 5 (15/10/2026):** compilação, testes unitários e Lint passaram. Os testes cobrem três âncoras não colineares, dados insuficientes, geometria colinear, mínimos quadrados com ruído, exclusão de uma distância muito discrepante e a integração com leituras RSSI recentes. A estimativa com três APs ainda precisa ser avaliada fisicamente no prédio, com coordenadas e calibração medidas.

| Uso planejado | Tecnologia |
| --- | --- |
| Linguagem e interface | Kotlin, Android Studio, Jetpack Compose e Canvas |
| Apresentação | MVVM, `ViewModel`, Coroutines e `StateFlow` |
| Persistência local | Room Database para APs conhecidos, logs, planta provisória e calibração RSSI; pontos mapeados e fingerprints em fases futuras |
| Coleta Android | `WifiManager`, `WifiRttManager` e `SensorManager` |
| Domínio | Modelos e algoritmos Kotlin independentes do Android |

Adicionar dependências somente na fase em que forem usadas. A base mínima Android 8.0 (API 26) permite o scanner Wi-Fi; **RTT exige Android 9 (API 28) ou superior e suporte de hardware**. A disponibilidade de cada sensor também deve ser verificada em execução.

### Permissões, privacidade e limites das APIs

- O scanner usa `ACCESS_WIFI_STATE` para ler resultados e, se solicitar novos scans com `startScan()`, `CHANGE_WIFI_STATE`. Para `getScanResults()`/`startScan()` com o `targetSdk` atual, solicitar `ACCESS_FINE_LOCATION` em tempo de execução e exigir os serviços de localização ligados. Em Android 12+, o pedido declara e solicita também `ACCESS_COARSE_LOCATION`, mas o scanner só prossegue com **localização precisa**. `NEARBY_WIFI_DEVICES` **não substitui** essa permissão para essas chamadas.
- Na fase de RTT, declarar e solicitar `NEARBY_WIFI_DEVICES` nos dispositivos Android 13+; manter `ACCESS_FINE_LOCATION`, pois o aplicativo **deriva posição física** dos sinais Wi-Fi. Não usar `neverForLocation` nem limitar `ACCESS_FINE_LOCATION` a `maxSdkVersion=32` neste caso. Validar permissões e disponibilidade antes de cada operação.
- Para contagem/detecção de passos, verificar a exigência de `ACTIVITY_RECOGNITION` (Android 10+) e solicitar a permissão na fase de sensores. Não adicionar acesso à localização em segundo plano apenas para atualizar a tela; qualquer funcionamento futuro em segundo plano exigirá desenho próprio e revisão das regras Android vigentes.
- `startScan()` é limitado pelo sistema: em Android 9+ uma app em primeiro plano pode solicitar, em regra, **4 scans a cada 2 minutos**; apps em segundo plano compartilham limite de **1 scan a cada 30 minutos**. O resultado pode ser antigo ou o pedido pode falhar. Usar o broadcast de resultados, verificar `EXTRA_RESULTS_UPDATED`, mostrar a idade da leitura e não tratar um scan solicitado como garantia de amostra nova. Planejar a coleta de 20–50 amostras por ponto ao longo do tempo, respeitando esse limite.
- SSID pode estar vazio/oculto, BSSID pode deixar de aparecer, APs podem mudar de canal e RSSI oscila por obstáculos, orientação do aparelho e pessoas. Logs ficam somente no banco local e foram excluídos do backup e da transferência de dados do Android. Antes de exportação/sincronização, definir retenção e consentimento.

Referências Android: [Kotlin integrado ao AGP](https://developer.android.com/build/migrate-to-built-in-kotlin), [configuração do Compose](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler), [scans Wi-Fi](https://developer.android.com/develop/connectivity/wifi/wifi-scan), [permissões de Wi-Fi](https://developer.android.com/develop/connectivity/wifi/wifi-permissions), [Wi-Fi RTT](https://developer.android.com/develop/connectivity/wifi/wifi-rtt) e [sensores de movimento](https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion).

## Arquitetura proposta

O pacote real do projeto é `com.project.mapaIMD`. A árvore abaixo é um **destino arquitetural**, não a estrutura já criada:

```text
com.project.mapaIMD
├── data
│   ├── wifi/          # WifiScanner, WifiRttScanner e adaptação das APIs Android
│   ├── sensors/       # SensorCollector e adaptação das leituras Android
│   ├── database/      # entidades, DAOs e banco Room
│   └── repository/    # combina fontes e entrega dados ao domínio
├── domain
│   ├── model/         # Position, AccessPoint, WifiMeasurement,
│   │                  # WifiFingerprint, SensorMeasurement
│   ├── positioning/   # RSSI, trilateração, matcher, PDR, fusão, map matching
│   └── usecase/       # ações de varredura, cadastro, mapeamento e localização
├── presentation
│   ├── scanner/       # scanner e seu ViewModel
│   ├── logs/          # histórico de scans e leituras
│   ├── accesspoints/  # cadastro dos APs conhecidos
│   ├── floorplan/     # editor da planta provisória
│   ├── plane/         # conversão entre metros e pixels
│   ├── localization/  # mapa, prévia RSSI e futura posição em tempo real
│   ├── mapping/       # coleta de fingerprints na planta
│   └── calibration/   # ajustes de RSSI e parâmetros do passo
└── MainActivity.kt
```

`data` conhece Android e persistência; `domain` contém regras e cálculos testáveis; `presentation` observa `StateFlow` dos ViewModels e desenha a interface Compose. Os repositórios impedem que telas manipulem diretamente `WifiManager` ou SQL. Já existem `MainActivity`, `domain/model`, `domain/positioning`, `data/wifi`, `data/database`, `data/repository` e as telas `presentation/scanner`, `presentation/logs`, `presentation/accesspoints`, `presentation/floorplan` e `presentation/localization`. A conversão metros ↔ pixels é compartilhada em `presentation/plane`. As demais pastas aparecem quando houver implementação. Começar em um único módulo `app`; separar módulos Gradle apenas quando houver ganho concreto.

### Contratos e coordenadas

- `Position(xMeters, yMeters, uncertaintyMeters?, timestampElapsedRealtimeNanos?)`: metros na planta. A origem `(0,0)` fica no centro da área de trabalho; X aumenta à direita e Y aumenta para cima. A conversão metros → pixels fica apenas na interface.
- `AccessPoint(bssid, ssid?, xMeters, yMeters, frequencyMhz?, supportsRtt?)`: BSSID é a chave de identificação; coordenadas são medidas fisicamente. SSID não é identificador único.
- `WifiMeasurement(bssid, ssid?, rssiDbm, frequencyMhz, timestampElapsedRealtimeNanos, supportsRtt?)`: representa uma observação e preserva a idade da leitura.
- `WifiFingerprint(position, measurements, capturedAtEpochMillis)`: guarda as observações brutas de uma posição; as estatísticas por BSSID serão acrescentadas na Fase 7. Não equivale a um único scan.
- `SensorMeasurement(kind, values, timestampElapsedRealtimeNanos)`: amostra de orientação, passos, aceleração, rotação ou campo magnético, conforme a fonte.

Definir explicitamente a base temporal das leituras Android antes de juntá-las: timestamps de scan/sensor podem usar relógio monotônico, enquanto data de registro é horário civil. Guardar também fonte e qualidade da estimativa para poder comparar métodos.

## Fluxo final esperado

```text
WifiManager ── BSSID, RSSI, frequência ─┬─> FingerprintMatcher ─┐
                                       └─> RSSI → distância ─> TrilaterationEngine ─┤
WifiRttManager ── distância, desvio, status ────────────────> Multilateração ─┤
                                                                       │
                                                           estimativa Wi-Fi
                                                                       │
SensorManager ── passos, orientação, aceleração, giroscópio ─> PdrTracker
                                                                       │
                                             estimativa Wi-Fi + PDR ─> PositionFusion
                                                                       │
                                                               MapMatcher + planta
                                                                       │
                                                        posição final (x, y) + erro
                                                                       │
                                                               mapa indoor Compose
```

RTT deve ser preferido à distância derivada de RSSI **quando a medição RTT for válida**. Sem RTT, usar fingerprinting e/ou RSSI conforme a cobertura de dados. Se não houver observações suficientes, exibir “posição indisponível” ou uma última posição claramente identificada como antiga, sem inventar coordenadas.

## Roadmap

Checkboxes indicam **implementação ou documentação efetivamente concluída**, não intenção. Ao finalizar uma fase, atualizar aqui as tarefas, decisões, problemas e resultados. O scanner Wi-Fi é o primeiro MVP funcional.

### Fase 0 — Preparação do projeto

- [x] Registrar a estrutura e a configuração atuais do projeto (`app`, API mínima 26, SDK alvo 37).
- [x] Documentar arquitetura MVVM proposta, tecnologias, permissões e limites das APIs Wi-Fi neste README.
- [x] Configurar Kotlin integrado ao AGP, Compose, ViewModel, Coroutines e suporte a StateFlow.
- [x] Criar os modelos básicos `Position`, `AccessPoint`, `WifiMeasurement`, `WifiFingerprint` e `SensorMeasurement` em Kotlin puro.
- [x] Declarar permissões Wi-Fi no manifesto e criar a política que identifica permissões de execução faltantes para scan e RTT.
- [x] Criar `MainActivity` inicial em Compose, depois conectada ao scanner na Fase 1.

### Fase 1 — Scanner Wi-Fi (primeiro MVP)

- [x] Criar `WifiScanner` e a tela Compose `ScannerScreen`, com ViewModel e estados de carregamento, permissão negada, Wi-Fi/localização desligados e erro.
- [x] Solicitar localização precisa em tempo de execução, observar `SCAN_RESULTS_AVAILABLE_ACTION` e distinguir resultados atualizados de resultados antigos.
- [x] Mostrar SSID, **BSSID**, RSSI em dBm, frequência em MHz, banda aproximada (2,4/5/6 GHz), horário/idade da leitura e suporte a RTT anunciado pelo AP quando identificável.
- [x] Limitar novos pedidos de scan a um intervalo mínimo de 30 segundos e informar rejeição, timeout e leituras antigas.
- [ ] Validar em aparelho físico: visualizar APs reais e suas intensidades, testar permissão negada, Wi-Fi/localização desligados e verificar que a interface não trava.

### Fase 2 — Cadastro dos pontos de acesso

- [x] Cadastrar APs conhecidos por `bssid`, `ssid`, `x`, `y`, `frequency` e `supportsRtt`; coordenadas em metros (ex.: `AA:BB:CC:11:22:33`, `x=3,5`, `y=8,2`).
- [x] Adicionar Room, DAO/repositório e tela para listar, editar e remover APs. Validar formato e duplicidade de BSSID, coordenadas numéricas finitas e coordenadas idênticas às de outro AP.
- [x] Escolher o BSSID de um AP detectado na última leitura salva, preenchendo SSID, frequência e suporte RTT a partir dela; definir X/Y em um plano cartesiano clicável ou por campos numéricos sincronizados. A escala do desenho cresce para mostrar coordenadas digitadas fora do intervalo inicial.
- [x] Adicionar a aba **Logs** com histórico persistente das tentativas de scan e suas leituras. Cada BSSID observado recebe um número sequencial estável, exibido como `AP #0001`; é apenas uma referência visual e não substitui o BSSID nem o cadastro de APs conhecidos. Leituras incluem SSID, BSSID, RSSI, frequência, horário e indicação de RTT. Scans sem leituras também aparecem com seu estado.

### Fase 3 — Planta do prédio

- [x] Definir origem `(0,0)` no centro, X à direita, Y para cima e uma área de trabalho inicial de −10 a +10 m em ambos os eixos, ajustável até ±200 m. O desenho representa **um andar**.
- [x] Criar a aba **Planta** com Canvas Compose desenhável: escolher Parede ou Porta e traçar por arraste ou dois toques, ver prévia, APs cadastrados e lista dos trechos salvos. Permitir desfazer, excluir um trecho e limpar o desenho com confirmação.
- [x] Persistir paredes, portas e escala em Room, com migração 1 → 2 que preserva APs e logs; manter a transformação metros ↔ pixels na apresentação.
- [x] Registrar que uma planta real pode ser importada e alinhada a essas coordenadas futuramente. A grade atual é provisória e não representa, por si, os limites físicos do prédio.
- [ ] Identificar salas, corredores, paredes externas e portas conforme medições reais; exibir a posição estimada quando houver um algoritmo de localização implementado.

**Uso da planta provisória:** marque APs conhecidos na aba **APs**; eles aparecem na planta. Na aba **Planta**, selecione **Parede** ou **Porta** e arraste o dedo entre os extremos, ou toque duas vezes para definir início e fim. Para representar uma passagem, desenhe a porta sobre o trecho correspondente da parede. Use **Área maior/menor** para ajustar a escala; isso não altera as coordenadas salvas. Cada trecho é uma linha entre duas coordenadas em metros. O desenho é um rascunho medido pelo usuário, sem reconhecimento automático de salas ou navegação por portas nesta fase.

### Fase 4 — RSSI para distância

- [x] Implementar em Kotlin puro o baseline de perda logarítmica `d = 10 ^ ((A - RSSI) / (10 * n))`, com `d` em metros, `A` = RSSI medido a ~1 m e `n` = expoente de perda do ambiente. Rejeitar parâmetros inválidos e distâncias acima de 200 m; limitar o mínimo exibido a 0,2 m.
- [x] Permitir o ajuste de `A` (−100 a −20 dBm) e `n` (1,0 a 6,0) para o ambiente inteiro na aba **Mapa** e persisti-los em Room. Os valores iniciais `A = −50 dBm` e `n = 2,5` são apenas exemplos; precisam ser medidos no prédio.
- [x] Criar a aba **Mapa** com planta, APs cadastrados, círculos de distância RSSI, lista de distâncias e uma posição indicativa por centro ponderado quando houver pelo menos 2 APs com leitura recente. Ocultar a indicação após 2 minutos sem leitura. Mostrar o método e a ausência de erro medido.
- [x] Registrar que RSSI **não é distância confiável** em interiores por reflexões, paredes e variação temporal; usar o modelo principalmente para comparação experimental. O centro ponderado é uma prévia, não trilateração e não respeita paredes nesta fase.

**Como usar o Mapa:** cadastre ao menos três BSSIDs em posições não colineares na aba **APs**, faça uma busca na aba **Scanner** e abra **Mapa**. O sistema associa leituras e posições pelo BSSID exato. Ajuste `A` e `n` depois de medir sinais em distâncias conhecidas. A tela mostra distâncias e uma posição apenas enquanto as leituras têm até 2 minutos. Com dois APs, mantém a prévia por centro ponderado; com três ou mais, exibe o ajuste por trilateração. O resíduo e a incerteza interna são diagnósticos do modelo, não medições de precisão real.

O modelo de perda logarítmica é um ponto de partida experimental; medições indoor podem oscilar bastante por multipercurso e obstáculos ([estudo sobre o modelo RSSI em interiores](https://pmc.ncbi.nlm.nih.gov/articles/PMC7865262/)).

### Fase 5 — Trilateração e multilateração

- [x] Criar `TrilaterationEngine`: receber APs com `(x, y, distância)` e devolver `Position(x, y)` com incerteza interna calculada a partir dos resíduos e da geometria, sem apresentá-la como erro físico validado.
- [x] Começar com 3 APs não colineares; detectar geometria degenerada, medições inválidas ou insuficientes.
- [x] Estender para mais de 3 APs por mínimos quadrados não lineares; mostrar resíduos por AP e retirar uma distância fortemente discrepante quando sobram pelo menos três âncoras com geometria utilizável.

O ajuste minimiza a soma dos quadrados entre cada distância RSSI e a distância da posição estimada ao AP. O mapa mostra o resíduo RMS e sinaliza uma distância excluída. Uma exclusão exige resíduo inicial acima de 1,5 m, redução do RMS superior a 50% e discrepância da âncora retirada acima de 3 m e três vezes o RMS restante. Isso é uma heurística diagnóstica, não uma garantia de identificação de AP defeituoso. Com APs quase alinhados, a tela não inventa uma solução.

### Fase 6 — Wi-Fi RTT

- [ ] Criar `WifiRttScanner` com `WifiRttManager`; verificar Android 9+, `FEATURE_WIFI_RTT`, disponibilidade atual e APs compatíveis com FTM/802.11mc ou 802.11az.
- [ ] Coletar distância, desvio padrão, status e timestamp; descartar medições inválidas e respeitar limites de ranging.
- [ ] Preferir RTT válido à distância RSSI; retornar automaticamente a RSSI/fingerprinting quando RTT não estiver disponível.

### Fase 7 — Mapeamento Wi-Fi

- [ ] Criar `MappingScreen` para selecionar uma posição conhecida `(x, y)` na planta e iniciar **Coletar amostras**.
- [ ] Reunir cerca de 20–50 amostras por ponto ao longo do tempo, sem presumir que scans repetidos retornam dados novos.
- [ ] Persistir `WifiFingerprint` com média, mediana, desvio padrão, mínimo, máximo e contagem de RSSI por BSSID; registrar hora, dispositivo e condições da coleta.

### Fase 8 — Fingerprinting

- [ ] Criar `FingerprintMatcher` que compara o vetor RSSI atual com fingerprints mapeados por BSSID.
- [ ] Implementar KNN com distância euclidiana no espaço de RSSI; definir tratamento explícito de APs ausentes e APs novos.
- [ ] Implementar Weighted KNN e comparar experimentalmente **RSSI + trilateração** com **fingerprint + KNN**; registrar resultados na seção de testes.

### Fase 9 — Sensores do celular

- [ ] Criar `SensorCollector` usando `SensorManager`, sem lógica de sensores nas telas.
- [ ] Verificar disponibilidade de `TYPE_ACCELEROMETER`, `TYPE_GYROSCOPE`, `TYPE_ROTATION_VECTOR`, `TYPE_STEP_DETECTOR`, `TYPE_STEP_COUNTER` e `TYPE_MAGNETIC_FIELD`.
- [ ] Modelar orientação, passos, aceleração, rotação e timestamp; tratar ausência de sensores e permissão de atividade quando exigida.

### Fase 10 — Pedestrian Dead Reckoning (PDR)

- [ ] Criar `PdrTracker`, inicializado por uma posição Wi-Fi, e detectar passos pelos sensores disponíveis.
- [ ] Aplicar `xNovo = x + distancia * cos(angulo)` e `yNovo = y + distancia * sin(angulo)` em um referencial coerente com a planta.
- [ ] Começar com comprimento médio de passo configurável, acompanhar deriva acumulada e depois estudar comprimento dinâmico.

### Fase 11 — Fusão de localização

- [ ] Criar `PositionFusion` para combinar fingerprint, RSSI, RTT, PDR e orientação; Wi-Fi corrige posição absoluta e sensores acompanham deslocamento entre correções.
- [ ] Começar com pesos/confiança e leituras sincronizadas, rejeitando observações antigas ou inválidas.
- [ ] Estudar filtro de Kalman, Extended Kalman Filter e Particle Filter; avaliar Particle Filter quando as restrições da planta estiverem disponíveis.

### Fase 12 — Map matching

- [ ] Representar paredes, salas, corredores, portas e áreas navegáveis.
- [ ] Criar `MapMatcher` para impedir posições dentro de paredes e trajetórias que atravessam paredes sem porta; escolher correção plausível considerando trajetória e incerteza.

### Fase 13 — Localização em tempo real

- [x] Disponibilizar uma prévia de mapa e posição indicativa na Fase 4, atualizada quando um novo scan é salvo e ocultada quando a leitura envelhece.
- [ ] Completar `LocalizationScreen` com trajetória recente, precisão estimada e posição em tempo real validada.
- [ ] Atualizar marcador suavemente sem esconder a incerteza nem suavizar através de paredes; indicar posição ausente ou desatualizada.

### Fase 14 — Diagnóstico

- [ ] Criar modo de diagnóstico com RSSI por AP, distância RSSI/RTT, fingerprint escolhido, posições Wi-Fi/PDR/final, orientação, passos e erro estimado.
- [ ] Registrar logs com timestamps e fonte de cada leitura; preparar exportação futura para análise.

### Fase 15 — Testes de precisão

- [ ] Definir pontos reais na planta (ex.: `P01=(2,2)`, `P02=(5,2)`, `P03=(8,2)`), repetir estimativas por ponto e registrar dispositivo, condições e cobertura de APs.
- [ ] Calcular erro médio, mediano, RMSE, desvio padrão e percentil 90 em metros.
- [ ] Comparar trilateração RSSI, KNN, Weighted KNN, RTT, fingerprint + PDR e fusão completa, somente onde o método estiver disponível.
- [ ] Preencher a seção **Resultados experimentais** com amostras, metodologia e números reais.

### Fase 16 — Otimizações futuras

- [ ] Avaliar múltiplos andares/prédios, detecção automática de andar, escadas, elevadores e barômetro.
- [ ] Avaliar sincronização com servidor, mapa compartilhado e crowdsourcing de fingerprints.
- [ ] Avaliar importação de plantas, calibração automática, aprendizado de máquina, modelos probabilísticos e localização colaborativa.
- [ ] Avaliar BLE Beacons, Ultra-Wideband (UWB) e visualização 3D.

## Estratégia de testes

Os algoritmos do domínio devem ter testes unitários com entradas conhecidas e casos degenerados: conversão RSSI/distância e calibração; trilateração e multilateração; comparação de fingerprints, APs ausentes e Weighted KNN; deslocamento e orientação PDR; pesos/filtros de fusão; e map matching junto a paredes e portas. Os testes em aparelho físico devem cobrir permissões negadas, Wi-Fi/localização desligados, ausência de RTT/sensores, scans limitados e leituras antigas.

### Resultados experimentais

Ainda não há medições. Preencher após a Fase 15, sem usar valores simulados como resultado real.

| Data e cenário | Dispositivo | Método | Pontos × repetições | Erro médio | Mediana | RMSE | P90 | Observações |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| _A medir_ | — | — | — | — | — | — | — | — |

## Regras para evolução

1. Implementar uma fase por vez e evitar antecipar dependências ou funcionalidades distantes.
2. Atualizar este README e marcar `[x]` somente após implementação/verificação da tarefa.
3. Registrar decisões arquiteturais, problemas encontrados e resultados de testes físicos com data e condições.
4. Priorizar APIs oficiais, manter código organizado e lógica de negócio fora das telas Compose.
5. Para recursos dependentes de hardware ou permissão, oferecer fallback e informar o método efetivamente usado.

## Próxima tarefa

**Medir e calibrar o modelo RSSI no local:** conferir `A` a 1 m e ajustar `n` em distâncias conhecidas. Cadastrar pelo menos três APs não colineares e medir o erro da trilateração em pontos conhecidos. Completar a planta provisória com medidas reais e os testes físicos pendentes da Fase 1. Depois avançar para a **Fase 6 — Wi-Fi RTT**.
