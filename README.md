# SceneFlow

SceneFlow, film projelerini, sahneleri, oyuncuları, ekibi, çekim takvimini ve bütçeyi yöneten bir Java web uygulamasıdır. Bu çalışma, değişikliklerin otomatik testlerden geçerek doğrulanmış bir test ortamına ulaşmasını gösterir.

## Yerelde çalıştırma

1. Java 21 kurun ve JAVA_HOME değişkenini JDK klasörüne yönlendirin. PostgreSQL üzerinde sceneflow veritabanını oluşturun.
2. IntelliJ içinde SceneFlowApplication için DB_PASSWORD ve gerekirse SPRING_DATASOURCE_USERNAME tanımlayın. Yapay zekâ özellikleri için GEMINI_API_KEY ekleyin. Anahtarları repoya kaydetmeyin.
3. SceneFlowApplication sınıfını başlatın ve [giriş sayfasını](http://localhost:8081/login) açın. AI Test Merkezi için yönetmen hesabı kullanın.
4. Tüm testler için Docker ve Chrome çalışmaya hazır olmalıdır. Testcontainers ayrı bir PostgreSQL örneği açar.

PowerShell üzerinden tüm testleri çalıştırmak için proje kökünde şu komutu kullanın.

~~~powershell
.\mvnw.cmd clean test "-Dselenium.headless=true" "-Dselenium.delay=0"
~~~

Sadece ajanı ve rapor okumayı sınamak için aşağıdaki komut yeterlidir. Bu testler gerçek Gemini anahtarı gerektirmez.

~~~powershell
.\mvnw.cmd test "-Dtest=CiAgentTest,TestAgentServiceTest,TestReportServiceTest"
~~~

## Otomasyon ve teslim kanıtları

[GitHub Actions](https://github.com/SakineAlpay/sceneflow/actions) üzerinde main dalına gönderilen değişiklikler aşağıdaki sırayla doğrulanır.

| Aşama | Kontrol |
| --- | --- |
| Derleme | Maven Wrapper uygulamayı ve testleri Java 21 ile derler. |
| Birim testi | JUnit ve Mockito ile servis kuralları ve hata durumları sınanır. |
| Entegrasyon | Spring bağlamı ve PostgreSQL üzerinde bileşenlerin birlikte çalışması denetlenir. |
| E2E | Selenium, Chrome üzerinden kullanıcı akışlarını çalıştırır. |
| AI ajanı | Gemini raporları değerlendirir. Ajan yalnızca raporlarda yer alan bir servis testi sınıfını seçer. Maven seçilen sınıfı yeniden çalıştırır. |
| Paketleme | Başarılı testlerden sonra uygulama JAR dosyası hazırlanır. |
| Test ortamına dağıtım | Ayrı bir çalıştırıcı aynı JAR dosyasını PostgreSQL ile başlatır. Uygulama ve veritabanı sağlığı, giriş sayfasının HTTP 200 yanıtı ve parola alanı denetlenir. İş bitince geçici ortam kapanır. |

GitHub deposunda GEMINI_API_KEY bir Actions secret olarak tanımlanır. GEMINI_MODEL isteğe bağlıdır. Pull request çalıştırmalarında anahtar gerektiren ajan ve dağıtım adımları atlanır.

Bir aşama başarısız olursa dağıtım yapılmaz. Test hatası varsa ajan, Surefire XML kayıtlarındaki hata türünü ve ilk SceneFlow stack trace satırını kullanır. Ham hata metni ve konsol çıktısı bu analiz için modele gönderilmez. En fazla 20 hata değerlendirilir. Modelin önerdiği nedenler inceleme gerektirir.

| İndirilebilir çıktı | İçerik |
| --- | --- |
| sceneflow-test-reports | Maven Surefire test sonuçları |
| sceneflow-ai-report | Başarıda analysis.txt, selected.txt ve result.txt. Test hatası incelemesinde failure-analysis.txt |
| sceneflow-application | Dağıtımda kullanılan JAR |

## AI Test Merkezi

Yönetmen bir modül seçerek test senaryosu, eksik test analizi, hata incelemesi, rapor veya JUnit taslağı isteyebilir. Bu işlem seçilen modüle ait kaynak kodu ve test bilgilerini Gemini’ye iletir. Üretilen Java taslağı incelenmeden çalıştırılmaz. CI ajanı mevcut testlerden seçim yapar.

## Doğrulanmış sürüm

[0ec0742 için başarılı çalıştırma](https://github.com/SakineAlpay/sceneflow/actions/runs/52825162358/attempts/2) derleme, testler, AI analizi, seçilen testin tekrarı ve test dağıtımını kapsar. Bu sürümün yerel raporlarında 119 birim testi, 62 entegrasyon ve uygulama bağlamı testi, 39 Selenium testi bulunur. Sonraki değişiklikler için ilgili çalıştırmanın özetini kullanın.
