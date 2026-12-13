package org.delcom.ifs25013springbootdeliverycost.domain.entity;

/**
 * Referensi layanan yang dipakai sebuah estimasi. Nama kurir/layanan disalin (snapshot)
 * agar riwayat estimasi tetap terbaca walaupun tarif layanan berubah.
 *
 * @param serviceId   ID layanan
 * @param courier     nama kurir saat estimasi dibuat
 * @param serviceName nama layanan saat estimasi dibuat
 */
public record ServiceRef(int serviceId, String courier, String serviceName) {

    /** Label ringkas untuk UI. */
    public String label() {
        return courier + " " + serviceName;
    }
}
