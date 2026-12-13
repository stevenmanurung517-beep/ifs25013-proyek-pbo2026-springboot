package org.delcom.ifs25013springbootdeliverycost.domain.entity;

/**
 * Rute pengiriman.
 *
 * @param origin      kota/alamat asal
 * @param destination kota/alamat tujuan
 */
public record Route(String origin, String destination) {
}
