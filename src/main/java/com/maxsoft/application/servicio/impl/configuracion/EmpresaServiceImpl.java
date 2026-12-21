package com.maxsoft.application.servicio.impl.configuracion;

import com.maxsoft.application.modelo.Empresa;
import com.maxsoft.application.modelo.ParametroSistemaHistorial;
import com.maxsoft.application.repo.EmpresaRepo;
import com.maxsoft.application.repo.ParametroSistemaHistorialRepo;
import com.maxsoft.application.servicio.interfaces.configuracion.DatosEmpresa;
import com.maxsoft.application.servicio.interfaces.configuracion.EmpresaService;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Objects;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmpresaServiceImpl implements EmpresaService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EmpresaServiceImpl.class);

    /** Un logo más ancho se achica a esto (el ticket mide 80 mm; sobra para imprimir nítido). */
    static final int LOGO_ANCHO_MAXIMO = 600;

    private final EmpresaRepo repo;
    private final ParametroSistemaHistorialRepo historialRepo;

    public EmpresaServiceImpl(EmpresaRepo repo, ParametroSistemaHistorialRepo historialRepo) {
        this.repo = repo;
        this.historialRepo = historialRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public DatosEmpresa datos() {
        return repo.findFirstByOrderByCodigoAsc()
                .map(e -> new DatosEmpresa(e.getNombre(), e.getDiereccion(), e.getTelefono(), e.getRnc()))
                .orElse(new DatosEmpresa("", "", "", ""));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] logo() {
        return repo.findFirstByOrderByCodigoAsc().map(Empresa::getLogo).orElse(null);
    }

    @Override
    @Transactional
    public synchronized int guardar(DatosEmpresa datos, byte[] logoNuevo, boolean quitarLogo, String usuario) {
        DatosEmpresa nuevos = datos.normalizado();
        byte[] logo = logoNuevo != null ? prepararLogo(logoNuevo) : null;

        Empresa e = repo.findFirstByOrderByCodigoAsc().orElseGet(() -> {
            Empresa n = new Empresa();
            n.setFecha(new Date());
            return n;
        });
        DatosEmpresa antes = new DatosEmpresa(e.getNombre(), e.getDiereccion(), e.getTelefono(), e.getRnc());
        LocalDateTime ahora = LocalDateTime.now();
        int cambios = 0;

        for (DatosEmpresa.Campo c : DatosEmpresa.Campo.values()) {
            if (c == DatosEmpresa.Campo.LOGO || Objects.equals(antes.valor(c), nuevos.valor(c))) {
                continue;
            }
            historialRepo.save(new ParametroSistemaHistorial(c.getClave(), antes.valor(c), nuevos.valor(c),
                    usuario, ahora));
            cambios++;
        }
        e.setNombre(nuevos.nombre());
        e.setDiereccion(nuevos.direccion());
        e.setTelefono(nuevos.telefono());
        e.setRnc(nuevos.rnc());

        if (logo != null || quitarLogo && e.getLogo() != null) {
            historialRepo.save(new ParametroSistemaHistorial(DatosEmpresa.Campo.LOGO.getClave(),
                    descripcionLogo(e.getLogo()), descripcionLogo(logo), usuario, ahora));
            e.setLogo(logo);
            cambios++;
        }
        if (cambios > 0) {
            repo.save(e);
            log.info("Datos de la empresa: {} cambio(s) por {}", cambios, usuario);
        }
        return cambios;
    }

    /**
     * Comprueba que sea una imagen y, si es muy ancha, la achica (en PNG).
     *
     * @throws IllegalArgumentException si no es una imagen o pesa demasiado
     */
    static byte[] prepararLogo(byte[] archivo) {
        BufferedImage img;
        try {
            img = ImageIO.read(new ByteArrayInputStream(archivo));
        } catch (IOException ex) {
            img = null;
        }
        if (img == null) {
            throw new IllegalArgumentException("Logo: el archivo no es una imagen PNG o JPG.");
        }
        byte[] resultado = archivo;
        if (img.getWidth() > LOGO_ANCHO_MAXIMO) {
            int alto = Math.max(1, Math.round(img.getHeight() * (float) LOGO_ANCHO_MAXIMO / img.getWidth()));
            BufferedImage chica = new BufferedImage(LOGO_ANCHO_MAXIMO, alto, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = chica.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(img, 0, 0, LOGO_ANCHO_MAXIMO, alto, null);
            g.dispose();
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageIO.write(chica, "png", out);
                resultado = out.toByteArray();
            } catch (IOException ex) {
                throw new IllegalArgumentException("Logo: no se pudo procesar la imagen.", ex);
            }
        }
        if (resultado.length > DatosEmpresa.LOGO_MAXIMO_BYTES) {
            throw new IllegalArgumentException("Logo: la imagen pesa más de 1 MB; use una más liviana.");
        }
        return resultado;
    }

    static String descripcionLogo(byte[] logo) {
        if (logo == null || logo.length == 0) {
            return "Sin logo";
        }
        return "Imagen de " + Math.max(1, Math.round(logo.length / 1024.0)) + " KB";
    }
}
