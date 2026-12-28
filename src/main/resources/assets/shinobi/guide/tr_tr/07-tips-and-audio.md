# Pratik İpuçları ve Ses / Altyazı Ayarları

## Yeni Başlayanlar İçin 7 Pratik İpucu
1. **Çakra Toplamayı Unutmayın:** Savaş aralarında `{{key:key.shinobi.chakra_charge}}` tuşunu basılı tutarak çakranızı hızlı doldurun.
2. **Su ve Duvar Yürüyüşü Tek Tuştur:** `{{key:key.shinobi.water_walk}}` açıldığında hem suda yürür hem duvarlara tırmanırsınız; `Shift` ile suya dalıp duvardan ayrılabilirsiniz.
3. **Çift El İkili Tantō Kullanın:** **İkili Tantō**'yu ana elde sağ tıklayarak çekin; 1.2s içinde yapılan çapraz vuruş +2.0 bonus hasar verir.
4. **Kaçınma ve Duvar Sıçrayışı:** `A`/`D`/`S` çift basışla mermilerden kaçının, duvardayken `Space` ile hızla sıçrayın.
5. **Önce Ustalık Kasın:** Bir tekniği 50 ve 150 ustalığa ulaştırmak çakra maliyetini düşürür ve gücünü hızla artırır.
6. **Gölge Klonlarını Yönetin:** `Shift + Sağ Tık` ile tüm klonlarınızı Takip, Devriye veya Sabit Kal moduna alın.
7. **Görev Panosundan İlerleyin:** Köylerdeki 3×3 **Görev Panosu** erken XP ve eşya ödülleri için en hızlı kaynaktır.

## 8 Dilde Ses ve Altyazı Desteği
- Modda **49 ses olayı** ve **47 benzersiz altyazı anahtarı** (`shinobi.subtitle.*`) bulunur.
- Açmak için: **Seçenekler → Müzik ve Sesler → Altyazıları Göster: Açık**.
- Jutsu, silah, tuzak ve boss sesleri aktif dilinizde yön oklarıyla ekranda görünür.
## El Mührü Ritmi ve v1.2 İstemci Ayarları
- Jutsu kullanımları gecikmesiz kademeli bir **el mührü ritmi** (`seal_a`/`seal_b`/`seal_c`) çalar: hareket yeteneklerinde (`leap`, `water_walk`) sessiz, hızlı/dōjutsu yeteneklerinde 1 vuruş, orta seviye jutsularda 2 vuruş, Jonin–Kage imza jutsularında 3 vuruş.
- **Yeni İstemci Ayarları:** `showElementalComboHud` (varsayılan `true`) ve `enableHandSealRhythm` (varsayılan `true`).
- **Taktik İpucu:** Çağırma sinerjilerini element kombolarıyla birleştir — ör. **Toad Slam → Fireball** veya **Water Bullet → Chidori**.

## Köy İtibarı ve Savunma İpuçları (v1.3)
- Minimalist köy giriş bildirimini istemci ayarlarındaki `showVillageEntryBanner` (varsayılan `true`) ile açıp kapatabilirsiniz.
- 5 köyün itibar kademe ve puanlarını doğrudan **ProfileTab** üzerinden takip edebilirsiniz.
- **En İyi Ustalık Değeri:** Jutsularınızı kendi elementiyle eşleşen köy Sensei'sinde eğiterek **+%25 sinerji XP** kazanın.
- **Kurtuluş Yolu:** **Düşman (`< 0`)** durumuna düşerseniz köyün 32 blok çevresinde Rogue/Akatsuki yenerek itibarınızı tekrar `0`'a çıkarabilirsiniz.
- **Ses İpuçları:** `DEFEND_VILLAGE` dalga borusunu, element sinerjili antrenman mühür sesini ve itibar kademesi geçiş uyarılarını dinleyin.
