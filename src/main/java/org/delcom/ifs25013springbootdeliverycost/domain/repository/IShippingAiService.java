package org.delcom.ifs25013springbootdeliverycost.domain.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.AiShippingSuggestion;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;

import java.util.List;

/**
 * Port layanan AI yang menyarankan layanan pengiriman dari kebutuhan pengguna.
 */
public interface IShippingAiService {

    /**
     * Meminta AI memilih layanan terbaik dari katalog sesuai kebutuhan pengguna.
     *
     * @param prompt  kebutuhan pengiriman dalam bahasa bebas
     * @param catalog katalog layanan yang boleh dipilih
     * @return daftar saran
     * @throws DomainException jika komunikasi dengan AI atau pemrosesan hasil gagal
     */
    List<AiShippingSuggestion> recommend(String prompt, List<ShippingService> catalog) throws DomainException;
}
