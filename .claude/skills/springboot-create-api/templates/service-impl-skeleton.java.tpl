package {{groupId}}.business.service.impl.admin;

import {{groupId}}.business.service.AbstractBaseService;
import {{groupId}}.business.service.admin.{{Entity}}Service;
import {{groupId}}.entity.generator.{{Entity}};
import {{groupId}}.entity.generator.{{Entity}}Criteria;
import {{groupId}}.framework.enums.EDeleteFlag;
import {{groupId}}.framework.exception.type.ServiceException;
import {{groupId}}.persistence.dao.generator.{{Entity}}Mapper;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class {{Entity}}ServiceImpl extends AbstractBaseService implements {{Entity}}Service {

    private final {{Entity}}Mapper {{entity_camel}}Mapper;

    // {{METHOD_BLOCK_INSERT_HERE}}
    // LLM: add method impls for verbs being scaffolded.
    //
    // -- Create --
    // @Override
    // public {{Entity}} create{{Entity}}(Create{{Entity}}Dxo dxo) {
    //     {{Entity}} entity = dxo.convertTo{{Entity}}();
    //     // TODO: implement business validation (unique checks, etc.)
    //     {{entity_camel}}Mapper.insertSelective(entity);
    //     return entity;
    // }
    //
    // -- Get --
    // @Override
    // public {{Entity}} get{{Entity}}({{idType}} id) {
    //     {{Entity}}Criteria criteria = new {{Entity}}Criteria();
    //     criteria.createCriteria()
    //         .and{{IdField}}EqualTo(id)
    //         .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
    //     {{Entity}} entity = {{entity_camel}}Mapper.selectOneByExample(criteria);
    //     if (entity == null) {
    //         throw new ServiceException(HttpStatus.NOT_FOUND, "{{Entity}} not found: " + id);
    //     }
    //     return entity;
    // }
    //
    // -- List --
    // @Override
    // public Page<{{Entity}}> list{{Entity}}(List{{Entity}}Dxo dxo) {
    //     {{Entity}}Criteria criteria = new {{Entity}}Criteria();
    //     criteria.createCriteria().andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
    //     criteria.setOrderByClause({{Entity}}.Column.{{idField}}.asc());
    //     return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
    //             .doSelectPage(() -> {{entity_camel}}Mapper.selectByExample(criteria));
    // }
    //
    // -- Update --
    // @Override
    // public {{Entity}} update{{Entity}}(Update{{Entity}}Dxo dxo) {
    //     {{Entity}} existing = get{{Entity}}(dxo.getId());
    //     {{Entity}} patch = dxo.convertTo{{Entity}}();
    //     patch.set{{IdField}}(existing.get{{IdField}}());
    //     // TODO: implement business rules / conflict checks
    //     {{entity_camel}}Mapper.updateByPrimaryKeySelective(patch);
    //     return get{{Entity}}(existing.get{{IdField}}());
    // }
    //
    // -- Delete (soft) --
    // @Override
    // public void delete{{Entity}}({{idType}} id) {
    //     {{Entity}} existing = get{{Entity}}(id);
    //     {{Entity}} patch = new {{Entity}}();
    //     patch.set{{IdField}}(existing.get{{IdField}}());
    //     patch.setDelFlag(EDeleteFlag.DELETED.getCode());
    //     {{entity_camel}}Mapper.updateByPrimaryKeySelective(patch);
    // }
}
