package es.caib.paymentib.core.api.model.pago;

/**
 * Datos del pago que deben coincidir con los almacenados.
 */
public class DatosVerificarPago {

	private String sujetoPasivoNif;
	private String sujetoPasivoNombre;
	private String modelo;
	private String concepto;
	private String tasaId;
	private int importe;
	private int multiplicador = 1;

	public String getSujetoPasivoNif() {
		return sujetoPasivoNif;
	}

	public void setSujetoPasivoNif(final String sujetoPasivoNif) {
		this.sujetoPasivoNif = sujetoPasivoNif;
	}

	public String getSujetoPasivoNombre() {
		return sujetoPasivoNombre;
	}

	public void setSujetoPasivoNombre(final String sujetoPasivoNombre) {
		this.sujetoPasivoNombre = sujetoPasivoNombre;
	}

	public String getModelo() {
		return modelo;
	}

	public void setModelo(final String modelo) {
		this.modelo = modelo;
	}

	public String getConcepto() {
		return concepto;
	}

	public void setConcepto(final String concepto) {
		this.concepto = concepto;
	}

	public String getTasaId() {
		return tasaId;
	}

	public void setTasaId(final String tasaId) {
		this.tasaId = tasaId;
	}

	public int getImporte() {
		return importe;
	}

	public void setImporte(final int importe) {
		this.importe = importe;
	}

	public int getMultiplicador() {
		return multiplicador;
	}

	public void setMultiplicador(final int multiplicador) {
		this.multiplicador = multiplicador;
	}
}
