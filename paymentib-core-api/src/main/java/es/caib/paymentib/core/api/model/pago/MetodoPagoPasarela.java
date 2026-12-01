package es.caib.paymentib.core.api.model.pago;

import java.util.Objects;

/**
 * Método de pago identificado junto con la pasarela a la que pertenece.
 */
public final class MetodoPagoPasarela {

	private static final MetodoPagoPasarela NO_INFORMADO = new MetodoPagoPasarela();

	private final String pasarelaId;
	private final String metodoPagoId;

	public MetodoPagoPasarela(final String pasarelaId, final String metodoPagoId) {
		if (pasarelaId == null || pasarelaId.isEmpty() || metodoPagoId == null || metodoPagoId.isEmpty()) {
			throw new IllegalArgumentException("La pasarela y el método de pago son obligatorios");
		}
		this.pasarelaId = pasarelaId;
		this.metodoPagoId = metodoPagoId;
	}

	private MetodoPagoPasarela() {
		this.pasarelaId = null;
		this.metodoPagoId = null;
	}

	public static MetodoPagoPasarela noInformado() {
		return NO_INFORMADO;
	}

	public String getPasarelaId() {
		return pasarelaId;
	}

	public String getMetodoPagoId() {
		return metodoPagoId;
	}

	public boolean isNoInformado() {
		return pasarelaId == null;
	}

	@Override
	public boolean equals(final Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof MetodoPagoPasarela)) {
			return false;
		}
		final MetodoPagoPasarela that = (MetodoPagoPasarela) other;
		return Objects.equals(pasarelaId, that.pasarelaId)
				&& Objects.equals(metodoPagoId, that.metodoPagoId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(pasarelaId, metodoPagoId);
	}
}
