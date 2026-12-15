package com.lsxuan.sms.infrastructure.persistence.verification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lsxuan.sms.domain.verification.VerificationCode;
import com.lsxuan.sms.domain.verification.VerificationCodeRepository;
import com.lsxuan.sms.domain.verification.VerificationPurpose;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public class VerificationCodeRepositoryImpl implements VerificationCodeRepository {

    private final VerificationCodeMapper verificationCodeMapper;

    public VerificationCodeRepositoryImpl(VerificationCodeMapper verificationCodeMapper) {
        this.verificationCodeMapper = verificationCodeMapper;
    }

    @Override
    public void save(VerificationCode verificationCode) {

        if (verificationCodeMapper.insert(toDO(verificationCode)) != 1) {
            throw new IllegalStateException("Verification code could not be saved.");
        }
    }

    @Override
    public void update(VerificationCode verificationCode) {

        if (verificationCodeMapper.updateById(toDO(verificationCode)) != 1) {
            throw new IllegalStateException("Verification code could not be updated.");
        }
    }

    @Override
    public Optional<VerificationCode> findLatestUsable(String phone, VerificationPurpose purpose) {

        LambdaQueryWrapper<VerificationCodeDO> query = new LambdaQueryWrapper<>();

        // Hold the candidate rows until the verification transaction saves the result.
        query.eq(VerificationCodeDO::getPhone, phone).eq(VerificationCodeDO::getPurpose, purpose)
            .gt(VerificationCodeDO::getExpiresAt, LocalDateTime.now()).isNull(VerificationCodeDO::getVerifiedAt)
            .orderByDesc(VerificationCodeDO::getCreatedAt).orderByDesc(VerificationCodeDO::getId)
            .last("FOR UPDATE");

        return verificationCodeMapper.selectList(query).stream().map(this::toDomain).filter(VerificationCode::isUsable)
            .findFirst();
    }

    @Override
    public Optional<VerificationCode> findById(UUID id) {

        VerificationCodeDO verificationCodeDO = verificationCodeMapper.selectById(id);
        return Optional.ofNullable(verificationCodeDO).map(this::toDomain);
    }

    private VerificationCodeDO toDO(VerificationCode verificationCode) {

        VerificationCodeDO verificationCodeDO = new VerificationCodeDO();

        verificationCodeDO.setId(verificationCode.getId());
        verificationCodeDO.setPhone(verificationCode.getPhone());
        verificationCodeDO.setCodeHash(verificationCode.getCodeHash());
        verificationCodeDO.setPurpose(verificationCode.getPurpose());
        verificationCodeDO.setExpiresAt(verificationCode.getExpiresAt());
        verificationCodeDO.setCreatedAt(verificationCode.getCreatedAt());
        verificationCodeDO.setVerifiedAt(verificationCode.getVerifiedAt());
        verificationCodeDO.setFailedAttempts(verificationCode.getFailedAttempts());

        return verificationCodeDO;
    }

    private VerificationCode toDomain(VerificationCodeDO verificationCodeDO) {
        return VerificationCode.reconstitute(verificationCodeDO.getId(), verificationCodeDO.getPhone(),
            verificationCodeDO.getCodeHash(), verificationCodeDO.getPurpose(), verificationCodeDO.getExpiresAt(),
            verificationCodeDO.getCreatedAt(), verificationCodeDO.getVerifiedAt(),
            verificationCodeDO.getFailedAttempts());
    }
}
