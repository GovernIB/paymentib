package es.caib.paymentib.core.ejb;

import java.util.Date;
import java.util.List;

import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.interceptor.Interceptors;

import es.caib.paymentib.plugins.api.EntidadPago;
import es.caib.paymentib.plugins.api.TypeIdioma;
import es.caib.paymentib.plugins.api.TypeModoValidacion;
import es.caib.paymentib.plugins.api.TypeEstadoPago;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ejb.interceptor.SpringBeanAutowiringInterceptor;

import es.caib.paymentib.core.api.model.comun.ConstantesRolesAcceso;
import es.caib.paymentib.core.api.model.pago.DatosSesionPago;
import es.caib.paymentib.core.api.model.pago.MetodoPagoPasarela;
import es.caib.paymentib.core.api.model.types.TypeFiltroFecha;
import es.caib.paymentib.core.api.service.PagoBackService;

@Stateless
@Interceptors(SpringBeanAutowiringInterceptor.class)
@TransactionAttribute(value = TransactionAttributeType.NOT_SUPPORTED)
public class PagoBackServiceBean implements PagoBackService {

	@Autowired
	private PagoBackService service;

	@Override
	@PermitAll
	public String obtenerLogoBack() {
		return service.obtenerLogoBack();
	}

	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN, ConstantesRolesAcceso.CONSULTA })
	public List<EntidadPago> obtenerEntidadesPagoPasarela(String idPasarelaPago, TypeIdioma idioma) {
		return service.obtenerEntidadesPagoPasarela(idPasarelaPago, idioma);
	}


	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN, ConstantesRolesAcceso.CONSULTA })
	public List<DatosSesionPago> listaPagos(final String filtro, final Date fechaDesde, final Date fechaHasta,
			final TypeFiltroFecha tipoFecha, final String filtroClaveTramitacion, final String filtroTramite, final Integer filtroVersion,
			final String filtroPasarela, final String filtroEntidad, final String filtroAplicacion, final String filtroLocATIB,
			final MetodoPagoPasarela filtroMetodoPago,
			final String filtroIdentificador, final TypeEstadoPago filtroEstado, final Double filtroImporte,
			final String filtroNIF, final String filtroNombre, final Integer filtroUnidades) {
		return service.listaPagos(filtro, fechaDesde, fechaHasta, tipoFecha, filtroClaveTramitacion, filtroTramite,
									filtroVersion, filtroPasarela, filtroEntidad, filtroAplicacion, filtroLocATIB,
									filtroMetodoPago,
									filtroIdentificador, filtroEstado, filtroImporte, filtroNIF, filtroNombre, filtroUnidades);
	}

	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN, ConstantesRolesAcceso.CONSULTA })
	public List<String> listaPasarelas() {
		return service.listaPasarelas();
	}

	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN, ConstantesRolesAcceso.CONSULTA })
	public List<String> listaEntidades() {
		return service.listaEntidades();
	}

	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN, ConstantesRolesAcceso.CONSULTA })
	public List<String> listaAplicaciones() {
		return service.listaAplicaciones();
	}

	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN, ConstantesRolesAcceso.CONSULTA })
	public List<MetodoPagoPasarela> listaMetodosPago() {
		return service.listaMetodosPago();
	}

	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN, ConstantesRolesAcceso.CONSULTA })
	public DatosSesionPago getPagoByCodigo(final Long codigo) {
		return service.getPagoByCodigo(codigo);
	}

	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN, ConstantesRolesAcceso.CONSULTA })
	public DatosSesionPago getPagoByIdentificador(final String identificador) {
		return service.getPagoByIdentificador(identificador);
	}

	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN })
	public void confirmarPago(final String identificador, final Date fechaPago, final String usuarioConfirmacion) {
		service.confirmarPago(identificador, fechaPago, usuarioConfirmacion);
	}

	@Override
	@RolesAllowed({ ConstantesRolesAcceso.SUPER_ADMIN, ConstantesRolesAcceso.CONSULTA })
	public TypeModoValidacion obtenerModoValidacionPasarela(String pasarelaId) {
		return service.obtenerModoValidacionPasarela(pasarelaId);
	}

	@Override
	@PermitAll
	public String obtenerDirectorioAyudaExterna() {
		return service.obtenerDirectorioAyudaExterna();
	}

	@Override
	@PermitAll
	public String obtenerFiltroInicial(){
		return service.obtenerFiltroInicial();
	}

}
