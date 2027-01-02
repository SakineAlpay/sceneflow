# SceneFlow

SceneFlow, film projelerini, sahneleri, oyuncuları, ekibi, çekim takvimini ve bütçeyi yöneten bir Java web uygulamasıdır. Bu çalışma, değişikliklerin otomatik testlerden geçerek doğrulanmış bir test ortamına ulaşmasını gösterir.

## Canlı ortam

Uygulama: https://sceneflow.onrender.com

GitHub Actions kontrolleri başarılı olunca Render, main dalındaki sürümü otomatik dağıtır ve /actuator/health adresiyle sağlığını denetler. Ücretsiz planda ilk açılış yaklaşık bir dakika sürebilir.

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

## Test sonuçları ve kapsam

31 Aralık 2026 tarihli yerel Maven çalıştırmasında 279 testin tamamı geçti. Hata, başarısızlık veya atlanan test yoktu. CI ajanının mevcut bir sınıfı tekrar çalıştırması bu sayıya eklenmedi.

| Test grubu | Sayı | Örnek kontrol |
| --- | ---: | --- |
| Birim | 178 | 146 servis, 28 controller ve 4 CI ajanı testi |
| Entegrasyon ve uygulama bağlamı | 62 | Servisler, HTTP istekleri ve PostgreSQL arasındaki veri akışı |
| Selenium E2E | 39 | Yönetmenin atadığı sahnenin ilgili oyuncunun hesabında görünmesi |
| **Toplam** | **279** | **279 başarılı** |

JaCoCo ile 1.831 satırın 1.661’inin (%90,72) ve 698 koşul dalının 502’sinin (%71,92) çalıştırıldığı ölçüldü. Metot kapsamı %94,79 oldu. Bu oranlar testlerin hangi kodu çalıştırdığını gösterir. Tüm olası davranışların doğrulandığı anlamına gelmez.

Kapsamı yeniden ölçmek için aşağıdaki komutu proje kökünde çalıştırın. Sonuçları tarayıcıda `target/site/jacoco/index.html` dosyasından inceleyin.

~~~powershell
.\mvnw.cmd clean org.jacoco:jacoco-maven-plugin:0.8.13:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.13:report "-Dselenium.headless=true" "-Dselenium.delay=0"
~~~

## Kontrollü hata deneyi

Otomatik ulaşım giderlerinde birim fiyat pozitif olmalıdır. [GeneratedServiceTest](src/test/java/com/sceneflow/service/GeneratedServiceTest.java) sıfır ve negatif fiyatların reddedildiğini doğrular. Ayrı bir çalışma kopyasında aynı teste 1,00 TL eklendi. Servis geçerli fiyatı kabul ettiği için üçüncü denemede beklenen istisna oluşmadı.

AI Test Merkezi, Maven raporundan başarısız üçüncü denemeyi, `AssertionFailedError` türünü ve `GeneratedServiceTest.java:45` konumunu gösterdi. Gemini test girdisini kontrol etmeyi önerdi. Girdiyi inceleyince hatanın test beklentisinden kaynaklandığı doğrulandı. Bilerek başarısız olan örnek ana dala eklenmedi.

## GitHub Actions kayıtları

- [Son uygulama sürümü e8fa6b5](https://github.com/SakineAlpay/sceneflow/actions/runs/52933534261) için aşamalar ve indirilebilir raporlar.
- [Başarısız çalıştırma örneği](https://github.com/SakineAlpay/sceneflow/actions/runs/52164555648) sırasında AI rapor analizi başarısız oldu ve dağıtım atlandı. Bu kayıt yerel birim fiyat deneyinden bağımsızdır.
