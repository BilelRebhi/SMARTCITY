import {AuthService} from './auth';
export const modules = [
{"path":"events","label":"Events","detail":"City calendar and registrations","icon":"M4 5h16v16H4z M4 10h16 M8 3v4 M16 3v4"},
{"path":"municipal","label":"Municipal services","detail":"Applications and tracking","icon":"M2 9l10-6 10 6H2 M5 12v6 M12 12v6 M19 12v6 M2 21h20"},
{"path":"urban-incident","label":"Incidents","detail":"Local issues and repairs","icon":"M12 3L2 21h20z M12 10v4 M12 17v.5"},
{"path":"mobility","label":"Mobility","detail":"Routes and traffic","icon":"M6 18h12a4 4 0 000-8H8a3 3 0 010-6h10 M3 18a2 2 0 104 0 2 2 0 10-4 0"},
{"path":"ecocity","label":"EcoCity","detail":"Environmental alerts and stations","icon":"M4 17C0 5 14 7 21 3c0 12-5 19-15 15 M3 21l12-11"},
{"path":"smart-places","label":"Smart Places","detail":"Facilities and community activities","icon":"M12 22S4 14 4 9a8 8 0 1116 0c0 5-8 13-8 13 M9 9a3 3 0 106 0 3 3 0 10-6 0"},
{"path":"citizen-participation","label":"Citizen participation","detail":"My profile and community","icon":"M8 11a4 4 0 100-8 4 4 0 100 8 M1 21a7 7 0 0114 0 M16 4a4 4 0 010 7 M17 14q6 1 6 7"}
];
export function visibleModules(auth:AuthService){
 if (!auth.username()) return modules;
 if (!auth.roles().length) return [];
 return auth.staff() || auth.citizen() ? modules : modules.filter(m=>['urban-incident','mobility','citizen-participation'].includes(m.path));
}
