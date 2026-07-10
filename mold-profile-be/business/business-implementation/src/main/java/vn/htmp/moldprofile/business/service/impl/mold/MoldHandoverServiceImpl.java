package vn.htmp.moldprofile.business.service.impl.mold;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.business.event.MoldActivityEvent;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldHandoverService;
import vn.htmp.moldprofile.business.util.JsonUtil;
import vn.htmp.moldprofile.dto.mold.handover.dxo.HandoverDxo;
import vn.htmp.moldprofile.dto.mold.handover.response.HandoverResponse;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse.TrialFileData;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.entity.generator.MoldHandover;
import vn.htmp.moldprofile.entity.generator.MoldHandoverCriteria;
import vn.htmp.moldprofile.entity.generator.MoldHandoverFile;
import vn.htmp.moldprofile.entity.projection.HandoverFileRow;
import vn.htmp.moldprofile.framework.constants.TrialFile;
import vn.htmp.moldprofile.framework.enums.EActivityAction;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EFileStatus;
import vn.htmp.moldprofile.framework.enums.EMoldStage;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.framework.storage.FileStorageService;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldHandoverMapper;
import vn.htmp.moldprofile.persistence.dao.generator.FileEntityMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldHandoverFileMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldHandoverMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@AllArgsConstructor
public class MoldHandoverServiceImpl extends AbstractBaseService implements MoldHandoverService {

    private final MoldMapper moldMapper;
    private final MoldHandoverMapper moldHandoverMapper;
    private final MoldHandoverFileMapper moldHandoverFileMapper;
    private final CustomMoldHandoverMapper customMoldHandoverMapper;
    private final FileEntityMapper fileMapper;
    private final FileStorageService storage;
    private final ApplicationEventPublisher events;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public HandoverResponse.HandoverData handover(HandoverDxo dxo) {
        Long moldId = dxo.getMoldId();
        ensureMoldExists(moldId);
        Mold m = moldMapper.selectByPrimaryKey(moldId);
        if (!EMoldStage.DEVELOP.getCode().equals(m.getStage())) {
            throw new ServiceException(HttpStatus.CONFLICT, "Khuôn không ở trạng thái chờ bàn giao");
        }

        // Pha 1: validate ext + size TOÀN BỘ file trước khi store bất kỳ file nào — tránh mồ côi
        // file trên đĩa nếu 1 file lỗi giữa chừng rồi transaction rollback (cùng lý do 2-pha ở
        // MoldTrialServiceImpl.record).
        List<ValidatedFile> validated = new ArrayList<>();
        if (dxo.getFiles() != null) {
            for (MultipartFile file : dxo.getFiles()) {
                if (file == null || file.isEmpty()) continue;
                validated.add(validateFile(file));
            }
        }

        MoldHandover h = new MoldHandover();
        h.setMoldId(moldId);
        h.setHandoverDate(dxo.getHandoverDate() != null ? dxo.getHandoverDate() : new Date());
        h.setReceiver(dxo.getReceiver());
        h.setNote(dxo.getNote());
        h.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        moldHandoverMapper.insertSelective(h);

        // Pha 2: store từng file đã validate + link vào bản ghi bàn giao vừa tạo.
        List<TrialFileData> fileData = new ArrayList<>();
        for (ValidatedFile vf : validated) {
            FileEntity f = storeFile(vf, "mold_handover/" + moldId + "/");
            MoldHandoverFile link = new MoldHandoverFile();
            link.setHandoverId(h.getId());
            link.setFileId(f.getId());
            link.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
            moldHandoverFileMapper.insertSelective(link);
            fileData.add(new TrialFileData(f.getId(), vf.original(), f.getContentType(), TrialFile.IMAGE_EXT.contains(vf.ext())));
        }

        // Bàn giao xong → khuôn chính thức sang sản xuất (rule nghiệp vụ MOLD xác nhận).
        Mold patch = new Mold();
        patch.setMoldId(moldId);
        patch.setStage(EMoldStage.PRODUCTION.getCode());
        moldMapper.updateByPrimaryKeySelective(patch);

        events.publishEvent(MoldActivityEvent.forMold(EActivityAction.UPDATE.getCode(), moldId, m.getCode(),
                "Bàn giao khuôn " + m.getCode() + " sang sản xuất",
                JsonUtil.toJsonOrNull(objectMapper, Map.of("stage", "develop->production", "handover", true))));

        log.info("MoldHandoverRecorded moldId={} handoverId={} receiver={} files={}",
                moldId, h.getId(), h.getReceiver(), fileData.size());

        return HandoverResponse.HandoverData.of(h, fileData);
    }

    @Override
    public HandoverResponse getHandover(Long moldId) {
        ensureMoldExists(moldId);
        MoldHandoverCriteria c = new MoldHandoverCriteria();
        c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        MoldHandover h = moldHandoverMapper.selectOneByExample(c);
        if (h == null) {
            return HandoverResponse.of(null);
        }
        List<TrialFileData> files = new ArrayList<>();
        for (HandoverFileRow r : customMoldHandoverMapper.findFilesByHandoverId(h.getId())) {
            boolean img = r.getExt() != null && TrialFile.IMAGE_EXT.contains(r.getExt().toLowerCase());
            files.add(new TrialFileData(r.getFileId(), r.getOriginalName(), r.getContentType(), img));
        }
        return HandoverResponse.of(HandoverResponse.HandoverData.of(h, files));
    }

    @Override
    public FileEntity handoverFile(Long fileId) {
        FileEntity f = customMoldHandoverMapper.findHandoverFile(fileId);
        if (f == null) throw new ServiceException(HttpStatus.NOT_FOUND, "Handover file not found: " + fileId);
        return f;
    }

    @Override
    public Resource download(Long fileId) {
        return new PathResource(storage.resolve(handoverFile(fileId).getStoragePath()));
    }

    /** Validate ext (whitelist {@link TrialFile#ALLOWED_EXT}) + size (≤ {@link TrialFile#MAX_SIZE_BYTES}), KHÔNG store. */
    private ValidatedFile validateFile(MultipartFile file) {
        String original = StringUtils.defaultIfBlank(file.getOriginalFilename(), "unnamed");
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 && dot < original.length() - 1 ? original.substring(dot + 1).toLowerCase() : "";
        if (!TrialFile.ALLOWED_EXT.contains(ext))
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Định dạng file không hỗ trợ: ." + ext);
        if (file.getSize() > TrialFile.MAX_SIZE_BYTES)
            throw new ServiceException(HttpStatus.PAYLOAD_TOO_LARGE, "File vượt 25MB: " + original);
        return new ValidatedFile(file, original, ext);
    }

    /** Store 1 file đã validate lên {@code storage} dưới {@code pathPrefix{uuid}.ext} + insert row {@code files}(STORED). */
    private FileEntity storeFile(ValidatedFile vf, String pathPrefix) {
        String rel = pathPrefix + UUID.randomUUID() + "." + vf.ext();
        long written;
        try (InputStream in = vf.file().getInputStream()) { written = storage.store(rel, in); }
        catch (IOException e) { throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR, "Lưu file thất bại"); }
        FileEntity f = new FileEntity();
        f.setOriginalName(vf.original()); f.setStoragePath(rel); f.setExt(vf.ext().toUpperCase());
        f.setContentType(vf.file().getContentType()); f.setSizeBytes(written);
        f.setStatus(EFileStatus.STORED.getCode()); f.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        fileMapper.insertSelective(f);
        return f;
    }

    /** Khuôn active theo id; 404 nếu không tồn tại / đã xóa mềm. */
    private void ensureMoldExists(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (moldMapper.countByExample(c) == 0) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
    }

    /** File bàn giao đã qua validate ext + size ở pha 1, chờ store ở pha 2 (xem {@link #handover}). */
    private record ValidatedFile(MultipartFile file, String original, String ext) {}
}
